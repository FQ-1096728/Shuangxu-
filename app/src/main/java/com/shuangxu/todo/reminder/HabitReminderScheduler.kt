package com.shuangxu.todo.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar

/**
 * 打卡任务的每日提醒调度。
 *
 * 为什么不用 `setRepeating`：从 API 19 起它就被降级成不精确重复，跨休眠时可能漂到十几分钟后；
 * 而且「今天已经打过卡」的情况下不该再响。所以这里用「一次性闹钟 + 触发后重排明天」——
 * 每天都在真实触发的那一刻重新算下一个时刻，跨天、改时间、打卡状态变化都能自然吸收。
 */
object HabitReminderScheduler {

    const val ACTION_REMIND = "com.shuangxu.todo.HABIT_REMIND"
    const val ACTION_CHECK_IN = "com.shuangxu.todo.HABIT_CHECK_IN"
    const val EXTRA_TODO_ID = "todo_id"

    /** 已排过闹钟的任务 id，用来在任务被删除/改成别的类型时把残留闹钟撤掉 */
    private const val PREF = "shuangxu_habit_alarms"
    private const val KEY_IDS = "ids"

    /**
     * 上一次重排时所依据的「打卡任务状态」。完全没变就直接跳过——
     * 改一条普通待办的标题、勾掉一件无关的事，都没必要把全部闹钟撤了再排一遍。
     * 进程重启后为 null，会照常重排一次（闹钟可能在进程不在时丢了）。
     */
    private var lastSignature: String? = null

    /**
     * 全量重排：任务增删改、打卡状态变化、开机、改时间后都走这里。
     *
     * @param force 开机、覆盖安装、改系统时间这类「闹钟一定已经失效」的场景传 true，
     *              不能因为状态签名相同就跳过。
     */
    fun sync(context: Context, force: Boolean = false) {
        val app = context.applicationContext
        val habits = TodoRepository.get(app).todos.value.filter { it.isHabit }

        val signature = habits.joinToString("|") {
            "${it.id}:${it.habitRemindMinute}:${it.isCheckedInToday}:${it.isHabitEnded}"
        }
        if (!force && signature == lastSignature) return
        lastSignature = signature

        // 先撤掉已删除 / 改类型任务遗留的闹钟与通知
        val previous = scheduledIds(app)
        val current = habits.map { it.id }.toSet()
        (previous - current).forEach {
            cancel(app, it)
            HabitNotification.cancel(app, it)
        }

        // 更新：先撤旧闹钟再排下一次，改过提醒时间不会残留旧闹钟
        habits.forEach {
            cancel(app, it.id)
            schedule(app, it)
        }
        saveIds(app, habits.filter { it.hasReminder() }.map { it.id }.toSet())

        AppLog.d(
            "Reminder",
            "重排打卡提醒：${habits.count { it.hasHabitReminder }} 个任务带提醒，" +
                "共 ${habits.size} 个打卡任务"
        )
    }

    /** 给单个任务排下一次提醒；不具备条件时顺手撤掉 */
    fun schedule(context: Context, todo: Todo) {
        val app = context.applicationContext
        val minute = todo.habitRemindMinute
        if (!todo.isHabit || minute !in 0..1439 || todo.isHabitEnded) {
            cancel(app, todo.id)
            return
        }

        val triggerAt = nextTriggerAt(todo, minute)
        val manager = app.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(app, todo.id)

        // 与手机系统闹钟联动：授权了精确闹钟就交给系统闹钟框架（状态栏可见、Doze 下准点）；
        // 未授权、或系统仍拒绝调用时当场回退为「允许休眠时触发」，误差可能有几分钟，但不会丢提醒。
        val preferAlarmClock = TaskReminderScheduler.canScheduleExact(app)
        val mode = SystemAlarmPlacer.place(
            manager = manager,
            triggerAt = triggerAt,
            pending = pending,
            show = showIntent(app, todo.id),
            preferAlarmClock = preferAlarmClock,
            label = "打卡「${todo.title}」"
        )

        if (mode != SystemAlarmPlacer.Mode.NONE) {
            AppLog.d(
                "Reminder",
                "已排提醒「${todo.title}」→ ${formatTime(triggerAt)}" +
                    if (mode == SystemAlarmPlacer.Mode.ALARM_CLOCK) "" else "（非精确）"
            )
        }
    }

    fun cancel(context: Context, todoId: String) {
        val app = context.applicationContext
        val manager = app.getSystemService(AlarmManager::class.java) ?: return
        runCatching { manager.cancel(pendingIntent(app, todoId)) }
    }

    /** 下一次该响的时间：今天还没打卡且时间未过 → 今天；否则明天 */
    fun nextTriggerAt(todo: Todo, minute: Int, now: Long = System.currentTimeMillis()): Long {
        val h = minute / 60
        val m = minute % 60
        if (!todo.isCheckedInToday) {
            val today = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (today > now + 1_000L) return today
        }
        return Calendar.getInstance().apply {
            timeInMillis = startOfDay(now)
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
        }.timeInMillis
    }

    private fun Todo.hasReminder(): Boolean = hasHabitReminder && !isHabitEnded

    private fun formatTime(ms: Long): String =
        android.text.format.DateFormat.format("M-d HH:mm", ms).toString()

    /** 系统闹钟列表里点「即将响铃」时打开应用 */
    private fun showIntent(context: Context, todoId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            todoId.hashCode() + 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun pendingIntent(context: Context, todoId: String): PendingIntent {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(EXTRA_TODO_ID, todoId)
        }
        // requestCode 用 id 的哈希：同一个任务永远覆盖同一个闹钟，不会越排越多
        return PendingIntent.getBroadcast(
            context,
            todoId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduledIds(context: Context): Set<String> =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getStringSet(KEY_IDS, emptySet())?.toSet() ?: emptySet()

    private fun saveIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_IDS, ids).apply()
    }
}
