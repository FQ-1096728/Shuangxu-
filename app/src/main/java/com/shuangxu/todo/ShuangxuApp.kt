package com.shuangxu.todo

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Process
import com.shuangxu.todo.data.PreferencesRepository
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.island.SuperIslandManager
import com.shuangxu.todo.reminder.HabitNotification
import com.shuangxu.todo.reminder.HabitReminderScheduler
import com.shuangxu.todo.reminder.TaskAlarmNotifier
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.widget.WidgetRefresh

class ShuangxuApp : Application() {

    private var configReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()

        val prefs = PreferencesRepository.get(this).prefs.value
        // 日志先起来，后面所有初始化动作都能被记录下来
        AppLog.init(this, prefs.logRetentionDays, prefs.logVerbose == true)
        AppLog.installCrashHandler()
        AppLog.i("App", "Application.onCreate，pid=${Process.myPid()}")

        // 提前初始化仓储，保证小组件/广播在任何页面都能取到数据
        TodoRepository.get(this)
        SuperIslandManager.createChannel(this)

        registerConfigReceiver()
        AppLog.i("Widget", "启动自检：${WidgetRefresh.describe(this)}")
        WidgetRefresh.updateAll(this, "启动")
        SuperIslandManager.sync(this)
        // 进程起来时补排一次提醒：闹钟只在系统里存在，重装/被杀/关机后需要重建
        HabitReminderScheduler.sync(this)
        HabitNotification.ensureChannel(this)
        TaskReminderScheduler.sync(this)
        TaskAlarmNotifier.ensureChannels(this)
    }

    /**
     * 亮屏时轻刷一次小组件。
     *
     * 这里**只监听 SCREEN_ON**：深浅色、语言、改时间、跨天、开机、覆盖安装这些
     * 在 AndroidManifest 里已经由 [com.shuangxu.todo.widget.ConfigurationChangedReceiver]
     * 静态注册过，进程活着时两者会同时收到，等于同一件事刷新两遍小组件、写两遍日志、
     * 重排两遍闹钟。SCREEN_ON 是唯一的例外——它必须在进程存活时收，且只做一次无声刷新。
     *
     * Android 13 起运行时注册非系统广播必须显式声明导出标记，SCREEN_ON 是系统广播，
     * 用 RECEIVER_NOT_EXPORTED 即可（避免被其它应用伪造广播触发刷新）。
     */
    private fun registerConfigReceiver() {
        if (configReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                WidgetRefresh.updateAll(context.applicationContext, "亮屏", minIntervalMs = 2_000L)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
            configReceiver = receiver
        }.onFailure { AppLog.w("App", "注册配置变化监听失败", it) }
    }
}
