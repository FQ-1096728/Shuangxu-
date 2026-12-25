package com.shuangxu.todo.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import com.shuangxu.todo.util.AppLog

/**
 * 提醒排程的统一落点。
 *
 * 优先走 `setAlarmClock`（系统闹钟联动：状态栏闹钟图标、Doze 下准点唤醒）；
 * 未授权精确闹钟，或授权检查通过但系统仍拒绝调用（权限刚被撤销 / ROM 判定不一致）时，
 * 当场回退到 `setAndAllowWhileIdle`，避免一条提醒直接丢失。
 */
internal object SystemAlarmPlacer {

    enum class Mode { NONE, ALARM_CLOCK, INEXACT }

    fun place(
        manager: AlarmManager,
        triggerAt: Long,
        pending: PendingIntent,
        show: PendingIntent,
        preferAlarmClock: Boolean,
        label: String
    ): Mode {
        if (preferAlarmClock) {
            runCatching {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), pending)
                return Mode.ALARM_CLOCK
            }.onFailure {
                AppLog.e("Reminder", "系统闹钟联动排程被拒，回退非精确定时「$label」", it)
            }
        }
        return runCatching {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            Mode.INEXACT
        }.onFailure {
            AppLog.e("Reminder", "非精确提醒排程也失败「$label」", it)
        }.getOrDefault(Mode.NONE)
    }
}
