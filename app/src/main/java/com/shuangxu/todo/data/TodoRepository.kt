package com.shuangxu.todo.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shuangxu.todo.island.SuperIslandManager
import com.shuangxu.todo.reminder.HabitReminderScheduler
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

    /** 数据变化后同步小组件、超级岛与打卡提醒 */
    private fun afterChange() {
        WidgetRefresh.request(context)
        SuperIslandManager.sync(context)
        // 打卡提醒依赖「今天打没打卡 / 任务还在不在」，任何一次数据变化都重排一次最省心
        HabitReminderScheduler.sync(context)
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
        remindMinuteOfDay: Int = -1
    ): Todo {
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
            remindMinuteOfDay = if (remindMinuteOfDay in 0..1439) remindMinuteOfDay else null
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

    fun delete(id: String) {
        save(_todos.value.filterNot { it.id == id })
    }

    fun clearCompleted() {
        save(_todos.value.filterNot { it.done })
    }

    fun find(id: String): Todo? = _todos.value.firstOrNull { it.id == id }

    companion object {
        private const val KEY_DATA = "data"

        @Volatile
        private var instance: TodoRepository? = null

        fun get(context: Context): TodoRepository = instance ?: synchronized(this) {
            instance ?: TodoRepository(context.applicationContext).also { instance = it }
        }
    }
}
