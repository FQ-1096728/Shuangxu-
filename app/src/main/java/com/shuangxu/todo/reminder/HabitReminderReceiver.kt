package com.shuangxu.todo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.util.AppLog

/**
 * 打卡提醒的到点回调，以及通知上「打卡」按钮的处理。
 *
 * 闹钟是一次性的：每次进来都把该任务的下一次提醒重新排上，
 * 这样「今天打过了 → 明天再提醒」「打卡期结束 → 不再提醒」两个判断只在触发时做一次。
 */
class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val id = intent.getStringExtra(HabitReminderScheduler.EXTRA_TODO_ID)
        if (id.isNullOrBlank()) return

        val repo = TodoRepository.get(app)
        val todo = repo.find(id)
        if (todo == null || !todo.isHabit) {
            HabitReminderScheduler.cancel(app, id)
            HabitNotification.cancel(app, id)
            return
        }

        when (intent.action) {
            HabitReminderScheduler.ACTION_CHECK_IN -> {
                // 通知上直接打卡：显式置为已打卡，而不是 toggle，避免误触把今天的记录撤销掉
                repo.checkIn(id)
                HabitNotification.cancel(app, id)
                AppLog.d("Reminder", "从通知打卡：${todo.title}")
            }

            else -> {
                if (todo.isHabitEnded) {
                    HabitReminderScheduler.cancel(app, id)
                    return
                }
                if (todo.isCheckedInToday) {
                    // 今天已经打过卡了，直接把下一次排到明天
                    HabitReminderScheduler.schedule(app, todo)
                    return
                }
                HabitNotification.show(app, todo)
                HabitReminderScheduler.schedule(app, todo)
            }
        }
    }
}
