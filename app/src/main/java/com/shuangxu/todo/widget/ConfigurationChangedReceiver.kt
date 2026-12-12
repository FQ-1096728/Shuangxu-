package com.shuangxu.todo.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shuangxu.todo.reminder.HabitReminderScheduler
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.util.AppLog

/**
 * 系统广播（深浅色、语言、时间、跨天、开机、应用更新）到达时刷新小组件。
 * 小组件颜色取自 values / values-night 同名资源，刷新后即跟随新主题；
 * 跨天/改时间时刷新还能让「今天 08:00」这类相对时间不跑偏。
 */
class ConfigurationChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AppLog.d("Widget", "收到 ${intent.action}，刷新小组件")
        WidgetRefresh.updateAll(context.applicationContext, intent.action ?: "系统广播")

        // 关机/改系统时间/覆盖安装都会让已排的闹钟失效，这几类广播顺带重建打卡提醒。
        // force=true：这些场景下闹钟一定已经没了，不能因为状态没变就跳过。
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                HabitReminderScheduler.sync(context.applicationContext, force = true)
                TaskReminderScheduler.sync(context.applicationContext, force = true)
            }
        }
    }
}
