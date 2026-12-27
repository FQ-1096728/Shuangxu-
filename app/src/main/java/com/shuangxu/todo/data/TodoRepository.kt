package com.shuangxu.todo.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shuangxu.todo.island.SuperIslandManager
import com.shuangxu.todo.reminder.HabitReminderScheduler
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.widget.WidgetRefresh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 待办数据仓储。使用 SharedPreferences + Gson 做本地持久化，
 * 无数据库依赖，便于在没有 Android SDK 的环境里也能直接打开工程编译。
 */
class TodoRepository private constructor(private val context: Context) {

    private val prefs = context.getSharedPreferences("shuangxu_todos", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _todos = MutableStateFlow(load())
    val todos: StateFlow<List<Todo>> = _todos.asStateFlow()

    private val main = Handler(Looper.getMainLooper())
    private var lastSyncAt = 0L

    private val syncSoon = Runnable {
        lastSyncAt = SystemClock.elapsedRealtime()
        syncNow()
    }

    private fun load(): List<Todo> = try {
        val json = prefs.getString(KEY_DATA, null)
        if (json.isNullOrBlank()) emptyList()
        else gson.fromJson<List<Todo>>(json, object : TypeToken<List<Todo>>() {}.type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(list: List<Todo>) {
        _todos.value = list
        prefs.edit().putString(KEY_DATA, gson.toJson(list)).apply()
        afterChange()
    }

    /**
     * 数据变化后同步小组件、超级岛与打卡提醒。
     *
     * 这三件事每一件都不便宜：小组件要构建并推送 RemoteViews，超级岛要重发通知，
     * 打卡提醒要遍历全部任务、读写一份 SharedPreferences、逐条设置闹钟。
     * 用户连着勾掉五条待办时，以前就是把这套流程完整跑五遍。
     *
     * 策略：**第一次立即执行**（单次操作行为不变），350ms 内的后续变化合并成最后一次。
     * 界面状态 [_todos] 是同步更新的，不受影响。
     */
    private fun afterChange() {
        val now = SystemClock.elapsedRealtime()
        main.removeCallbacks(syncSoon)
        if (now - lastSyncAt >= SYNC_MIN_INTERVAL_MS) {
            lastSyncAt = now
            syncNow()
        } else {
            main.postDelayed(syncSoon, SYNC_MIN_INTERVAL_MS)
        }
    }

    private fun syncNow() {
        runCatching { WidgetRefresh.request(context) }
        runCatching { SuperIslandManager.sync(context) }
        runCatching { HabitReminderScheduler.sync(context) }
        runCatching { TaskReminderScheduler.sync(context) }
    }

    fun add(
        title: String,
        note: String = "",
        dueAt: Long = 0L,
        priority: Int = 1,
        startAt: Long = 0L,
        endAt: Long = 0L,
        allDay: Boolean = false,
        reminderMinutes: Int = -1,
        repeatRule: String = "none",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        kind: String = Todo.KIND_TASK,
        spanStartDay: Long = 0L,
        spanEndDay: Long = 0L,
        remindMinuteOfDay: Int = -1,
        alarmStyle: String = Todo.ALARM_NOTIFICATION,
        milestones: List<Milestone> = emptyList()
    ): Todo {
        val cleanMilestones = milestones
            .map { it.copy(title = it.title.trim()) }
            .filter { it.title.isNotEmpty() }
        val todo = Todo(
            title = title.trim(),
            note = note.trim(),
            dueAt = dueAt,
            startAt = startAt,
            endAt = endAt,
            allDay = allDay,
            priority = priority,
            reminderMinutes = reminderMinutes,
            repeatRule = repeatRule,
            tags = tags,
            pinned = pinned,
            kind = kind,
            spanStartDay = spanStartDay,
            spanEndDay = spanEndDay,
            remindMinuteOfDay = if (remindMinuteOfDay in 0..1439) remindMinuteOfDay else null,
            alarmStyle = if (alarmStyle == Todo.ALARM_CLOCK) Todo.ALARM_CLOCK else Todo.ALARM_NOTIFICATION,
            milestones = cleanMilestones.takeIf { it.isNotEmpty() }
        )
        save(listOf(todo) + _todos.value)
        return todo
    }

    /** 复制一条事项，作为新的未完成事项插入（打卡记录不带副本，从零开始） */
    fun duplicate(id: String): Todo? {
        val source = find(id) ?: return null
        val copy = source.copy(
            id = java.util.UUID.randomUUID().toString(),
            title = if (source.title.endsWith("（副本）")) source.title else "${source.title}（副本）",
            done = false,
            doneAt = 0L,
            checkIns = emptyList(),
            // 里程碑只带走步骤标题，勾选进度从头开始
            milestones = source.milestoneList
                .map { it.copy(id = java.util.UUID.randomUUID().toString(), done = false, doneAt = 0L) }
                .takeIf { it.isNotEmpty() },
            createdAt = System.currentTimeMillis()
        )
        save(listOf(copy) + _todos.value)
        return copy
    }

    fun update(todo: Todo) {
        save(_todos.value.map { if (it.id == todo.id) todo else it })
    }

    /**
     * 切换完成状态。
     * 打卡任务不是「一次性完成」，点击等于打今天的卡 —— 所以单独走打卡分支，
     * done 永远保持 false，不会掉进已完成列表里。
     */
    fun toggle(id: String) {
        save(_todos.value.map {
            when {
                it.id != id -> it
                it.isHabit -> it.toggleCheckIn()
                else -> it.copy(done = !it.done, doneAt = if (it.done) 0L else System.currentTimeMillis())
            }
        })
    }

    /**
     * 明确「打今天的卡」，不做 toggle。
     * 通知上的「打卡」按钮用它 —— 那条通知已经说明今天没打卡，
     * 万一因为时序问题被点两次，也不该把记录又撤掉。
     */
    fun checkIn(id: String) {
        save(_todos.value.map {
            if (it.id == id && it.isHabit && !it.isCheckedInToday) it.toggleCheckIn() else it
        })
    }

    /**
     * 明确「已完成」，不做 toggle。
     * 通知上的「完成」用它 —— 那条通知已经表明这条事项还没做完，
     * 万一被点两次，也不该把状态又翻回去。
     */
    fun complete(id: String) {
        save(_todos.value.map {
            if (it.id == id && !it.done && !it.isHabit) {
                it.copy(done = true, doneAt = System.currentTimeMillis())
            } else {
                it
            }
        })
    }

    /**
     * 勾选 / 取消长期任务的某一个里程碑。
     * 全部里程碑都勾上时，[Todo.toggleMilestone] 会把任务本身一并标记完成；
     * 取消任一步则任务回到未完成。保存后照常刷新小组件、超级岛与提醒。
     */
    fun toggleMilestone(id: String, milestoneId: String) {
        save(_todos.value.map { if (it.id == id) it.toggleMilestone(milestoneId) else it })
    }

    fun delete(id: String) {
        save(_todos.value.filterNot { it.id == id })
    }

    /** 备份恢复：用备份中的全部事项整体替换当前数据（保留原 id / 时间 / 打卡记录等） */
    fun replaceAll(list: List<Todo>) {
        save(list)
    }

    fun clearCompleted() {
        save(_todos.value.filterNot { it.done })
    }

    fun find(id: String): Todo? = _todos.value.firstOrNull { it.id == id }

    companion object {
        private const val KEY_DATA = "data"

        /** 连续操作时后台同步的最小间隔：既保证单次操作立刻生效，又不会一次勾选推五遍 */
        private const val SYNC_MIN_INTERVAL_MS = 350L

        @Volatile
        private var instance: TodoRepository? = null

        fun get(context: Context): TodoRepository = instance ?: synchronized(this) {
            instance ?: TodoRepository(context.applicationContext).also { instance = it }
        }
    }
}
