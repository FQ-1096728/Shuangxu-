package com.shuangxu.todo.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.R
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.util.AppLog

/**
 * 打卡提醒通知：一条通知就是一个可完成的动作 ——
 * 标题说明该打什么卡，正文给连续天数，右边直接放「打卡」按钮，不用先打开应用。
 */
object HabitNotification {

    private const val CHANNEL_ID = "shuangxu_habit"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "打卡提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "打卡任务的每日提醒，可直接在通知上打卡"
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    /** id 由任务 id 决定：同一天重复提醒只更新同一条，不会堆一屏 */
    fun idOf(todoId: String): Int = 3000 + todoId.hashCode()

    fun show(context: Context, todo: Todo) {
        val app = context.applicationContext
        ensureChannel(app)

        if (!canPost(app)) {
            AppLog.w("Reminder", "通知权限未开启，打卡提醒无法显示（${todo.title}）")
            return
        }

        val contentIntent = PendingIntent.getActivity(
            app,
            todo.id.hashCode(),
            Intent(app, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val checkInIntent = PendingIntent.getBroadcast(
            app,
            todo.id.hashCode(),
            Intent(app, HabitReminderReceiver::class.java).apply {
                action = HabitReminderScheduler.ACTION_CHECK_IN
                putExtra(HabitReminderScheduler.EXTRA_TODO_ID, todo.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val streakText = buildString {
            append(if (todo.habitStreak > 0) "连续 ${todo.habitStreak} 天，今天还没打卡" else "今天还没打卡")
            if (todo.habitTotal > 0) append(" · 累计 ${todo.habitTotal} 次")
            if (todo.spanDaysLeft > 0) append(" · 还剩 ${todo.spanDaysLeft} 天")
        }

        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_habit)
            .setContentTitle(todo.title.ifBlank { "打卡提醒" })
            .setContentText(streakText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(streakText))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(R.drawable.ic_stat_habit, "打卡", checkInIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(app).notify(idOf(todo.id), notification)
            AppLog.d("Reminder", "已发打卡提醒：${todo.title} · $streakText")
        }.onFailure { AppLog.e("Reminder", "发提醒失败", it) }
    }

    fun cancel(context: Context, todoId: String) {
        runCatching { NotificationManagerCompat.from(context).cancel(idOf(todoId)) }
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** 设置页展示用 */
    fun describe(context: Context): String {
        val notifications = if (canPost(context)) "通知已开启" else "通知未开启"
        val exact = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            "精确提醒可用"
        } else {
            val am = context.getSystemService(android.app.AlarmManager::class.java)
            if (am?.canScheduleExactAlarms() == true) "精确提醒可用" else "精确提醒未授权"
        }
        return "$notifications · $exact"
    }
}
