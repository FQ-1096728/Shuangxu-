package com.shuangxu.todo.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.util.AppLog
import java.util.Calendar

/**
 * 带时间事项的提醒调度。
 *
 * 和打卡提醒（[HabitReminderScheduler]）分开是有意的：打卡是「每天同一个时刻」，
 * 事项是「某个具体时间点，可能还带重复规则」，两者的取消键、重排时机、权限降级都不一样，
 * 混在一个调度器里会互相踩闹钟。
 *
 * 三种排法，按能力依次降级：
 * 1. `setAlarmClock`：系统级闹钟，状态栏出现闹钟图标、不受省电模式影响，准点响；
 * 2. `setExactAndAllowWhileIdle`：精确但不算「闹钟」，误差通常在秒级；
 * 3. `setAndAllowWhileIdle`：用户没开「闹钟与提醒」权限时的兜底，可能晚几分钟，但不会不响。
 */
object TaskReminderScheduler {

    const val ACTION_REMIND = "com.shuangxu.todo.TASK_REMIND"
    const val ACTION_DONE = "com.shuangxu.todo.TASK_REMIND_DONE"
    const val ACTION_SNOOZE = "com.shuangxu.todo.TASK_REMIND_SNOOZE"
    const val EXTRA_TODO_ID = "todo_id"
    const val EXTRA_TEST = "test"

    /** 「稍后提醒」推后多久 */
    const val SNOOZE_MINUTES = 10

    private const val PREF = "shuangxu_task_alarms"
    private const val KEY_IDS = "ids"

    /** 重复任务往后找下一次最多翻多少格（日重复足够覆盖一年多） */
    private const val MAX_LOOKAHEAD = 400

    private const val REQUEST_TEST = 0x7E57

    /** 上一次重排所依据的状态；进程重启后为 null，会照常重排一次 */
    private var lastSignature: String? = null

    // ------------------------------------------------------------------ 全量重排

    /**
     * 任务增删改、完成、开机、改系统时间后都走这里。
     *
     * @param force 开机 / 覆盖安装 / 改时间这类「闹钟一定已经失效」的场景传 true，
     *              不能因为状态签名相同就跳过。
     */
    fun sync(context: Context, force: Boolean = false) {
        val app = context.applicationContext
        val targets = TodoRepository.get(app).todos.value.filter { it.hasTimedReminder }

        val signature = targets.joinToString("|") {
            "${it.id}:${it.primaryTime}:${it.reminderMinutes}:${it.repeatRule}:${it.alarmStyleOrDefault}"
        }
        if (!force && signature == lastSignature) return
        lastSignature = signature

        // 先撤掉已经不需要的（删除、完成、改成无提醒、改成打卡任务）
        val previous = scheduledIds(app)
        val current = targets.map { it.id }.toSet()
        (previous - current).forEach { cancel(app, it) }

        var planned = 0
        targets.forEach { if (schedule(app, it)) planned++ }
        saveIds(app, current)

        AppLog.d(
            "Reminder",
            "重排事项提醒：$planned/${targets.size} 个已排" +
                "（系统闹钟 ${targets.count { it.isSystemAlarm }} 个）"
        )
    }

    /** 给单条事项排下一次提醒；不具备条件时顺手撤掉 */
    private fun schedule(app: Context, todo: Todo): Boolean {
        val triggerAt = nextTriggerAt(todo)
        if (triggerAt == null) {
            cancel(app, todo.id)
            return false
        }
        val manager = app.getSystemService(AlarmManager::class.java) ?: return false
        val pending = remindIntent(app, todo.id)
        val exact = canScheduleExact(app)
        val alarmClock = todo.isSystemAlarm && exact

        val ok = runCatching {
            when {
                alarmClock -> manager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, showIntent(app, todo.id)),
                    pending
                )
                exact -> manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pending
                )
                else -> manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pending
                )
            }
        }.onFailure {
            AppLog.e("Reminder", "排事项提醒失败「${todo.title}」（alarmClock=$alarmClock）", it)
        }.isSuccess

        if (ok) {
            AppLog.d(
                "Reminder",
                "已排${if (todo.isSystemAlarm) "系统闹钟" else "提醒"}「${todo.title}」→ " +
                    "${formatTime(triggerAt)}${if (exact) "" else "（非精确）"}"
            )
        }
        return ok
    }

    /** 取消某条事项的全部闹钟（含「稍后提醒」留下的那一个） */
    fun cancel(context: Context, todoId: String) {
        val app = context.applicationContext
        val manager = app.getSystemService(AlarmManager::class.java) ?: return
        runCatching { manager.cancel(remindIntent(app, todoId)) }
        runCatching { manager.cancel(snoozeIntent(app, todoId)) }
    }

    // ------------------------------------------------------------------ 时间计算

    /**
     * 下一次该响的时刻；没有可排的时刻返回 null。
     *
     * 提醒时刻 = 主时间 - 提前分钟数。已经过去的一次性事项不再排（避免刚建完就响），
     * 重复事项则按规则往后翻，直到落进未来。
     */
    fun nextTriggerAt(todo: Todo, now: Long = System.currentTimeMillis()): Long? {
        val base = todo.primaryTime
        if (base <= 0L) return null
        val lead = todo.reminderMinutes.coerceAtLeast(0) * 60_000L

        val first = base - lead
        if (first > now + 1_000L) return first
        if (todo.repeatRule == "none") return null

        val cal = Calendar.getInstance().apply { timeInMillis = base }
        repeat(MAX_LOOKAHEAD) {
            when (todo.repeatRule) {
                "daily" -> cal.add(Calendar.DAY_OF_MONTH, 1)
                "weekly" -> cal.add(Calendar.DAY_OF_MONTH, 7)
                "monthly" -> cal.add(Calendar.MONTH, 1)
                "workday" -> {
                    do {
                        cal.add(Calendar.DAY_OF_MONTH, 1)
                    } while (
                        cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                        cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                    )
                }
                else -> return null
            }
            val at = cal.timeInMillis - lead
            if (at > now + 1_000L) return at
        }
        return null
    }

    // ------------------------------------------------------------------ 稍后提醒

    /** 把这条事项推后几分钟再响一次（不改动它自己的时间） */
    fun snooze(context: Context, todo: Todo, minutes: Int = SNOOZE_MINUTES) {
        val app = context.applicationContext
        val manager = app.getSystemService(AlarmManager::class.java) ?: return
        val at = System.currentTimeMillis() + minutes * 60_000L
        val pending = snoozeIntent(app, todo.id)
        val exact = canScheduleExact(app)

        runCatching {
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
            AppLog.d("Reminder", "稍后提醒「${todo.title}」→ ${formatTime(at)}")
        }.onFailure { AppLog.e("Reminder", "排稍后提醒失败", it) }
    }

    // ------------------------------------------------------------------ 试响

    /**
     * 设置页「试响一次」：5 秒后走完整链路（闹钟权限 → 通知 → 全屏页），
     * 让用户不用等到某个整点才知道权限配没配好。返回响铃时刻。
     */
    fun fireTest(context: Context): Long {
        val app = context.applicationContext
        val at = System.currentTimeMillis() + 5_000L
        val manager = app.getSystemService(AlarmManager::class.java)
        val intent = Intent(app, TaskReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(EXTRA_TEST, true)
        }
        val pending = PendingIntent.getBroadcast(
            app,
            REQUEST_TEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (canScheduleExact(app) && manager != null) {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, testShowIntent(app)), pending)
            } else {
                manager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        }.onFailure { AppLog.e("Reminder", "试响排程失败", it) }
        return at
    }

    // ------------------------------------------------------------------ 能力查询

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    /**
     * Android 14 起「全屏提醒」也变成了一项需要用户确认的能力；
     * 低版本系统没有这个开关，一律视为可用。
     */
    fun canUseFullScreen(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        return manager?.canUseFullScreenIntent() ?: true
    }

    /** 设置页展示用的一句话状态 */
    fun describe(context: Context): String {
        val exact = if (canScheduleExact(context)) "精确闹钟已授权" else "精确闹钟未授权"
        val notify = if (HabitNotification.canPost(context)) "通知已开启" else "通知未开启"
        val full = if (canUseFullScreen(context)) "全屏可用" else "全屏被限制"
        return "$exact · $notify · $full"
    }

    // ------------------------------------------------------------------ PendingIntent

    private fun flags(): Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    /** requestCode 取 id 哈希：同一条事项永远覆盖同一个闹钟，不会越排越多 */
    private fun remindIntent(context: Context, todoId: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            todoId.hashCode(),
            Intent(context, TaskReminderReceiver::class.java).apply {
                action = ACTION_REMIND
                putExtra(EXTRA_TODO_ID, todoId)
            },
            flags()
        )

    private fun snoozeIntent(context: Context, todoId: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            todoId.hashCode() + 31,
            Intent(context, TaskReminderReceiver::class.java).apply {
                action = ACTION_REMIND
                putExtra(EXTRA_TODO_ID, todoId)
            },
            flags()
        )

    /** 系统闹钟列表里点「即将响铃」时打开应用 */
    private fun showIntent(context: Context, todoId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            todoId.hashCode() + 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            flags()
        )

    private fun testShowIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_TEST + 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            flags()
        )

    // ------------------------------------------------------------------ 状态存储

    private fun scheduledIds(context: Context): Set<String> =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getStringSet(KEY_IDS, emptySet())?.toSet() ?: emptySet()

    private fun saveIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_IDS, ids).apply()
    }

    private fun formatTime(ms: Long): String =
        android.text.format.DateFormat.format("M-d HH:mm", ms).toString()
}
