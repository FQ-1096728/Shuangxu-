package com.shuangxu.todo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.util.AppLog

/**
 * 事项提醒的入口：系统闹钟到点、通知上的「完成」、通知上的「稍后」。
 *
 * 只有一个接收器，是因为三件事都需要「先取出这条事项，再决定要不要改它」，
 * 拆成三个类会把同一段读取逻辑抄三遍，还容易把 id 兜底写丢。
 *
 * 到点后只在通知栏发声提醒（不再拉起全屏响铃页）；重复任务随后重排下一次系统闹钟。
 */
class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext

        if (intent.getBooleanExtra(TaskReminderScheduler.EXTRA_TEST, false)) {
            AppLog.i("Reminder", "试响触发")
            TaskAlarmNotifier.showTest(app)
            return
        }

        val id = intent.getStringExtra(TaskReminderScheduler.EXTRA_TODO_ID)
        if (id.isNullOrBlank()) return
        val todo = TodoRepository.get(app).find(id)

        when (intent.action) {
            TaskReminderScheduler.ACTION_DONE -> {
                TaskAlarmNotifier.cancel(app, id)
                if (todo != null) TodoRepository.get(app).complete(id)
                TaskReminderScheduler.sync(app, force = true)
                AppLog.d("Reminder", "通知上完成：${todo?.title ?: id}")
            }

            TaskReminderScheduler.ACTION_SNOOZE -> {
                TaskAlarmNotifier.cancel(app, id)
                if (todo != null) TaskReminderScheduler.snooze(app, todo)
                AppLog.d("Reminder", "稍后 ${TaskReminderScheduler.SNOOZE_MINUTES} 分钟：${todo?.title ?: id}")
            }

            else -> {
                if (todo == null || todo.done) {
                    AppLog.d("Reminder", "到点但事项已不存在或已完成，撤掉提醒：$id")
                    TaskAlarmNotifier.cancel(app, id)
                    TaskReminderScheduler.sync(app, force = true)
                    return
                }
                wakeBriefly(app)
                TaskAlarmNotifier.show(app, todo)
                // 重复任务要在响过之后把下一次排上；一次性任务则会在这里被跳过
                TaskReminderScheduler.sync(app, force = true)
            }
        }
    }

    /**
     * 持一下屏幕唤醒锁，给通知在这几秒内可靠地发出来。
     * 只持 10 秒并立即释放：这是「叫醒用户前的那一下」，不是长驻后台保活。
     */
    private fun wakeBriefly(app: Context) {
        runCatching {
            val manager = app.getSystemService(PowerManager::class.java) ?: return
            val lock = manager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "shuangxu:reminder"
            )
            lock.acquire(10_000L)
            lock.release()
        }
    }
}
