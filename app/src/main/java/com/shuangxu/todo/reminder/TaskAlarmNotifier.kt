package com.shuangxu.todo.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.R
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.util.AppLog

/**
 * 事项提醒的通知出口 —— 与手机系统闹钟联动的统一提醒。
 *
 * 到点由系统闹钟触发后，这里只发一条高优先级「闹钟提醒」通知：
 * - 使用闹钟音频通道（按闹钟音量发声，不被静音模式吞掉）；
 * - 常驻通知栏，点「完成」或「稍后 10 分钟」才消失；
 * - 不再拉起应用自己的全屏响铃页；点击通知直接回到应用。
 *
 * 通道一旦创建，声音等属性就由系统记住了，之后改代码也不会生效 —— 所以这里的属性
 * 只定一次；要调整只能引导用户去系统的通知设置里改。
 */
object TaskAlarmNotifier {

    const val CHANNEL_ALARM = "shuangxu_alarm"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        if (manager.getNotificationChannel(CHANNEL_ALARM) == null) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val channel = NotificationChannel(
                CHANNEL_ALARM,
                "系统闹钟联动提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "按闹钟音量响铃，在通知栏提醒；点「完成」或「稍后」才停"
                setSound(sound, attrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 550, 320, 550, 320, 800)
                // 需要用户在系统里授予「勿扰」访问才真正生效，没授予时系统会忽略这一项
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun idOf(todoId: String): Int = 4000 + todoId.hashCode()

    fun show(context: Context, todo: Todo) {
        val app = context.applicationContext
        ensureChannels(app)

        if (!HabitNotification.canPost(app)) {
            AppLog.w("Reminder", "通知权限未开启，事项提醒无法显示（${todo.title}）")
            return
        }

        val done = PendingIntent.getBroadcast(
            app,
            todo.id.hashCode() + 11,
            Intent(app, TaskReminderReceiver::class.java).apply {
                action = TaskReminderScheduler.ACTION_DONE
                putExtra(TaskReminderScheduler.EXTRA_TODO_ID, todo.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snooze = PendingIntent.getBroadcast(
            app,
            todo.id.hashCode() + 12,
            Intent(app, TaskReminderReceiver::class.java).apply {
                action = TaskReminderScheduler.ACTION_SNOOZE
                putExtra(TaskReminderScheduler.EXTRA_TODO_ID, todo.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val open = PendingIntent.getActivity(
            app,
            todo.id.hashCode(),
            Intent(app, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = buildString {
            append("系统闹钟联动")
            if (todo.primaryTime > 0L) {
                append(" · ")
                append(android.text.format.DateFormat.format("M月d日 HH:mm", todo.primaryTime))
            }
            if (todo.repeatRule != "none") append(" · ").append(repeatText(todo.repeatRule))
            if (todo.note.isNotBlank()) append("\n").append(todo.note)
        }

        val builder = NotificationCompat.Builder(app, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(todo.title.ifBlank { "事项提醒" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            // 闹钟通知保持常驻：按了「完成 / 稍后」才停，误滑掉也不会「悄悄错过」
            .setOngoing(true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .addAction(0, "完成", done)
            .addAction(0, "稍后 ${TaskReminderScheduler.SNOOZE_MINUTES} 分钟", snooze)

        runCatching {
            NotificationManagerCompat.from(app).notify(idOf(todo.id), builder.build())
            AppLog.d("Reminder", "已发系统闹钟联动提醒：${todo.title} · $body")
        }.onFailure { AppLog.e("Reminder", "发事项提醒失败", it) }
    }

    /** 设置页「试响一次」用：不落地任何数据，直接走一遍系统闹钟 → 通知链路 */
    fun showTest(context: Context) {
        val todo = Todo(
            // 固定 id：重复试响覆盖同一条通知
            id = "test-alarm",
            title = "系统闹钟联动测试",
            note = "听到闹钟声并看到这条通知，说明系统闹钟联动正常",
            dueAt = System.currentTimeMillis(),
            reminderMinutes = 0,
            alarmStyle = Todo.ALARM_CLOCK
        )
        show(context, todo)
    }

    fun cancel(context: Context, todoId: String) {
        runCatching { NotificationManagerCompat.from(context).cancel(idOf(todoId)) }
    }

    private fun repeatText(rule: String): String = when (rule) {
        "daily" -> "每天"
        "weekly" -> "每周"
        "monthly" -> "每月"
        "workday" -> "工作日"
        else -> ""
    }
}
