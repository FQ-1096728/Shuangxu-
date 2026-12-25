package com.shuangxu.todo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.shuangxu.todo.reminder.ExactAlarmGuard
import com.shuangxu.todo.ui.screens.HomeScreen
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.ShuangxuTheme
import com.shuangxu.todo.ui.theme.resolveDarkMode
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    /**
     * 「新建事项」请求计数。用计数而不是布尔值，是因为 Activity 是 singleTask：
     * 用户点小组件上的 + 时，应用可能已经在后台活着，只会走 onNewIntent，
     * 用一次性布尔量会丢掉第二次点击。
     */
    private val addRequests = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        if (intent.consumeAddRequest()) {
            AppLog.i("Widget", "从小组件进入：直接打开新建事项")
            addRequests.value += 1
        }

        setContent {
            val prefs by vm.prefs.collectAsState()
            val addTick by addRequests.collectAsState()
            val dark = resolveDarkMode(prefs.themeMode)
            // 状态栏与导航栏（含三键条）的图标深浅跟随应用主题，
            // 而不是跟随系统深色模式——应用设成深色、系统是浅色时，
            // 默认的自动判断会留下深色图标压在深色背景上，几乎看不见。
            SideEffect { syncSystemBarIcons(dark) }
            ShuangxuTheme(
                themeMode = prefs.themeMode,
                glassScale = prefs.glassScaleValue
            ) {
                CompositionLocalProvider(LocalCornerRadius provides prefs.cornerRadius.dp) {
                    HomeScreen(vm = vm, addRequests = addTick)
                }
            }
        }
    }

    /**
     * 让系统栏图标与应用的明暗保持一致。
     *
     * 三键导航条还会额外盖一层半透明纱罩（contrast enforcement），在暖白背景上是一块灰，
     * 关掉它，由图标深浅自己保证对比度；手势模式下没有这条，设置与否都不影响。
     */
    override fun onResume() {
        super.onResume()
        // 部分 ROM 不投递精确闹钟权限变化的系统广播；回到前台再比对一次授权状态，
        // 有变化就强制重排，让已有提醒立刻升级为系统闹钟联动（或回退为非精确）。
        ExactAlarmGuard.onPermissionMaybeChanged(this)
    }

    /**
     * 让系统栏图标与应用的明暗保持一致。
     *
     * 三键导航条还会额外盖一层半透明纱罩（contrast enforcement），在暖白背景上是一块灰，
     * 关掉它，由图标深浅自己保证对比度；手势模式下没有这条，设置与否都不影响。
     */
    private fun syncSystemBarIcons(dark: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    /** singleTask 复用已有实例时从这里进：补齐小组件 + 的外部启动入口 */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.consumeAddRequest()) {
            AppLog.i("Widget", "应用已在前台，收到新建事项请求")
            addRequests.value += 1
        }
    }

    /** 读取并清掉标记，避免旋转屏幕 / 重新 bind 时重复弹出新建面板 */
    private fun Intent.consumeAddRequest(): Boolean {
        val wanted = getBooleanExtra("open_add", false)
        if (wanted) removeExtra("open_add")
        return wanted
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
    }
}
