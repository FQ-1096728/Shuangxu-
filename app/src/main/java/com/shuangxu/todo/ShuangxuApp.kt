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
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.widget.WidgetRefresh

class ShuangxuApp : Application() {

    private var configReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()

        val prefs = PreferencesRepository.get(this).prefs.value
        // 日志先起来，后面所有初始化动作都能被记录下来
        AppLog.init(this, prefs.logRetentionDays)
        AppLog.installCrashHandler()
        AppLog.i("App", "Application.onCreate，pid=${Process.myPid()}")

        // 提前初始化仓储，保证小组件/广播在任何页面都能取到数据
        TodoRepository.get(this)
        SuperIslandManager.createChannel(this)

        registerConfigReceiver()
        AppLog.i("Widget", "启动自检：${WidgetRefresh.describe(this)}")
        WidgetRefresh.updateAll(this, "启动")
        SuperIslandManager.sync(this)
        // 进程起来时补排一次打卡提醒：闹钟只在系统里存在，重装/被杀/关机后需要重建
        HabitReminderScheduler.sync(this)
        HabitNotification.ensureChannel(this)
    }

    /**
     * 深浅色、语言、时间、跨天、开机等变化时刷新小组件。
     * Android 13 起运行时注册非系统广播必须显式声明导出标记，这里监听的都是系统广播，
     * 用 RECEIVER_NOT_EXPORTED 即可（避免被其它应用伪造广播触发刷新）。
     */
    private fun registerConfigReceiver() {
        if (configReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                AppLog.d("Widget", "配置变化 ${intent.action} → 刷新小组件")
                WidgetRefresh.updateAll(context.applicationContext, intent.action ?: "配置变化")
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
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
