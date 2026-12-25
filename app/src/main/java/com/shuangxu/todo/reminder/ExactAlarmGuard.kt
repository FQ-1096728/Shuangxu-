package com.shuangxu.todo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shuangxu.todo.util.AppLog

/**
 * 精确闹钟授权状态守卫。
 *
 * Android 14 起新装应用默认没有「闹钟和提醒」权限，此时已排的提醒只是降级后的非精确闹钟。
 * 用户去系统设置里开启权限后，必须把已有提醒重排一遍，才会升级成真正的系统闹钟联动。
 *
 * 两个触发点：
 * 1. 系统广播 `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`（官方推荐）；
 * 2. `MainActivity.onResume` 兜底——部分 ROM 不投递该广播，回到前台时再比对一次状态。
 * 用持久化的「上次见到的授权状态」去重，两个入口同时触发也只重排一次。
 */
object ExactAlarmGuard {

    private const val PREF = "shuangxu_exact_alarm_guard"
    private const val KEY_GRANTED = "granted_seen"

    const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

    fun onPermissionMaybeChanged(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val app = context.applicationContext
        val granted = TaskReminderScheduler.canScheduleExact(app)
        val prefs = app.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val seen = prefs.getBoolean(KEY_GRANTED, false)
        if (seen == granted) return
        prefs.edit().putBoolean(KEY_GRANTED, granted).apply()

        AppLog.i(
            "Reminder",
            "精确闹钟权限状态变化（${if (granted) "已授权" else "已撤销"}），强制重排全部提醒"
        )
        // 先重排打卡提醒，再重排事项提醒；force=true 跳过状态签名去重，确保旧闹钟被替换
        HabitReminderScheduler.sync(app, force = true)
        TaskReminderScheduler.sync(app, force = true)
    }
}

/**
 * 接收系统在用户开启「闹钟和提醒」权限后发出的广播。
 * 不能用运行时注册——授权时应用通常在后台甚至进程已死，只有静态清单注册收得到。
 */
class ExactAlarmPermissionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ExactAlarmGuard.ACTION_EXACT_ALARM_PERMISSION_CHANGED) return
        ExactAlarmGuard.onPermissionMaybeChanged(context)
    }
}
