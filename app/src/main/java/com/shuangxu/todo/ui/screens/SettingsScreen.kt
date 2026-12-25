package com.shuangxu.todo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import com.shuangxu.todo.ui.components.AppleGlassSurface
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.components.nexioSliderColors
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.reminder.HabitNotification
import com.shuangxu.todo.reminder.HabitReminderScheduler
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.NexioMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.SystemNavMode
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.widget.WidgetRefresh
import com.shuangxu.todo.viewmodel.MainViewModel
import kotlinx.coroutines.delay

private val THEME_LABELS = listOf("跟随系统", "浅色", "深色")

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onOpenTutorial: () -> Unit = {}
) {
    val colors = LocalShuangxuColors.current
    val prefs by vm.prefs.collectAsState()
    var search by remember { mutableStateOf("") }
    var showThemeOptions by remember { mutableStateOf(false) }
    var showRadius by remember { mutableStateOf(false) }
    var showWidgetPreview by remember { mutableStateOf(false) }
    var radius by remember { mutableStateOf(prefs.cornerRadius.toFloat()) }
    val context = LocalContext.current
    var logStatus by remember { mutableStateOf("") }
    var navStatus by remember { mutableStateOf("") }
    val nav = rememberSystemNav()
    var remindStatus by remember { mutableStateOf("") }
    var logUsage by remember { mutableStateOf("") }

    fun refreshLogUsage() {
        logUsage = "占用 ${AppLog.sizeText(context)} · ${AppLog.fileCount(context)} 个文件"
    }

    fun hit(text: String): Boolean = search.isBlank() || text.contains(search.trim(), ignoreCase = true)

    androidx.compose.runtime.LaunchedEffect(Unit) { refreshLogUsage() }

    // 预览页是设置页的下一级：返回键先退回设置页，而不是一路退出应用
    BackHandler(enabled = showWidgetPreview) { showWidgetPreview = false }

    if (showWidgetPreview) {
        // 预览页是下一级：淡入 + 轻微上浮，比硬切更接近系统二级页面的感觉
        var previewIn by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { previewIn = true }
        val pt by animateFloatAsState(
            targetValue = if (previewIn) 1f else 0f,
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            label = "previewIn"
        )
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = pt
                translationY = (1f - pt) * 18.dp.toPx()
            }
        ) {
            WidgetPreviewScreen(onBack = { showWidgetPreview = false })
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.glassChrome)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            val backPressed by backInteraction.collectIsPressedAsState()
            val backScale = rememberNexioPressScale(backInteraction, pressedScale = 0.9f)
            val backBg by animateNexioColor(
                targetValue = if (backPressed) colors.miCardAlt else Color.Transparent,
                durationMillis = 140
            )
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = backScale
                        scaleY = backScale
                    }
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(backBg)
                    .clickable(interactionSource = backInteraction, indication = null) { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = colors.miTextPrimary, modifier = Modifier.size(24.dp))
            }
            Text(
                "设置",
                style = MaterialTheme.typography.displaySmall,
                color = colors.miTextPrimary
            )
        }

        // 搜索胶囊：与导航栏同款柔光玻璃表面（半透明渐变 + 高光 + 发丝描边 + 轻投影）
        AppleGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .height(44.dp),
            radius = 22.dp,
            glowEnabled = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.miTextSecondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 15.sp, color = colors.miTextPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (search.isEmpty()) Text("搜索设置项", color = colors.miTextSecondary, fontSize = 15.sp)
                        else inner()
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (hit("个性化 外观 深色模式 主题 组件圆角 导航")) {
            Text(
                "个性化",
                style = MaterialTheme.typography.titleSmall,
                color = colors.miTextSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
            MiGroup(visible = true, index = 1) {
                MiSettingRow(
                    icon = Icons.Rounded.Palette,
                    iconColor = Color(0xFF7B61FF),
                    title = "深色模式",
                    subtitle = THEME_LABELS.getOrNull(prefs.themeMode) ?: "跟随系统"
                ) { showThemeOptions = !showThemeOptions }
                AnimatedVisibility(
                    visible = showThemeOptions,
                    enter = expandVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(180)),
                    exit = shrinkVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(120))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        THEME_LABELS.forEachIndexed { index, label ->
                            val selected = prefs.themeMode == index
                            val pillInteraction = remember { MutableInteractionSource() }
                            val pillScale = rememberNexioPressScale(pillInteraction, pressedScale = 0.95f)
                            val pillBg by animateNexioColor(
                                targetValue = if (selected) colors.accent else colors.miCardAlt,
                                durationMillis = 200
                            )
                            val pillText by animateNexioColor(
                                targetValue = if (selected) Color.White else colors.miTextSecondary,
                                durationMillis = 200
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .graphicsLayer {
                                        scaleX = pillScale
                                        scaleY = pillScale
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pillBg)
                                    .clickable(
                                        interactionSource = pillInteraction,
                                        indication = null
                                    ) { vm.setThemeMode(index) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = pillText,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
                MiSettingRow(
                    icon = Icons.Rounded.Widgets,
                    iconColor = Color(0xFF4A90E2),
                    title = "组件圆角",
                    subtitle = "${prefs.cornerRadius} dp · 全局生效"
                ) { showRadius = !showRadius }
                AnimatedVisibility(
                    visible = showRadius,
                    enter = expandVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(180)),
                    exit = shrinkVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(120))
                ) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                        Slider(
                            value = radius,
                            onValueChange = { radius = it },
                            onValueChangeFinished = { vm.setCornerRadius(radius.toInt()) },
                            valueRange = 4f..40f,
                            colors = nexioSliderColors()
                        )
                    }
                }
                MiSettingRow(
                    icon = Icons.Rounded.Swipe,
                    iconColor = Color(0xFF32ADE6),
                    title = "系统导航方式",
                    subtitle = if (nav.mode == SystemNavMode.ThreeButton)
                        "已自动适配 · 经典导航键" else "已自动适配 · 全面屏手势"
                ) {
                    navStatus = "当前 ${nav.detail}；切换导航方式后自动重算，无需重启"
                }
                if (navStatus.isNotBlank()) {
                    Text(
                        navStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.miTextSecondary,
                        modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                    )
                }
            }
        }

        MiGroup(visible = hit("桌面小部件 小组件 widget 预览 刷新"), index = 2) {
            MiSettingRow(
                icon = Icons.Rounded.Widgets,
                iconColor = Color(0xFF34C759),
                title = "桌面小部件",
                subtitle = "速览 / 清单 / 全景 · 真实预览 + 自检"
            ) { showWidgetPreview = true }
            MiSettingRow(
                icon = Icons.Rounded.Refresh,
                iconColor = Color(0xFF4A90E2),
                title = "立即刷新桌面小组件",
                subtitle = WidgetRefresh.describe(context)
            ) {
                WidgetRefresh.updateAll(context, "设置页手动刷新")
                logStatus = "已推送刷新：" + WidgetRefresh.describe(context)
                refreshLogUsage()
            }
        }

        MiGroup(visible = hit("提醒 打卡 通知 闹钟 权限 系统 全屏 电池 自启动"), index = 3) {
            MiSettingRow(
                icon = Icons.Rounded.Alarm,
                iconColor = Color(0xFFE74C3C),
                title = "闹钟与提醒权限",
                subtitle = if (TaskReminderScheduler.canScheduleExact(context)) {
                    "已授权 · 系统闹钟会准点响铃"
                } else {
                    "未授权 · 闹钟可能晚几分钟（点按去开启）"
                }
            ) { remindStatus = openExactAlarmSettings(context) }
            MiSettingRow(
                icon = Icons.Rounded.Notifications,
                iconColor = Color(0xFFFF9500),
                title = "通知权限",
                subtitle = if (HabitNotification.canPost(context)) "已开启，打卡提醒可以送达" else "未开启，提醒不会显示（点按去开启）"
            ) {
                val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
                    .onFailure { remindStatus = "无法打开通知设置，请到系统设置里手动开启" }
            }
            MiSettingRow(
                icon = Icons.Rounded.Fullscreen,
                iconColor = Color(0xFF0A84FF),
                title = "全屏提醒",
                subtitle = when {
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                        "当前系统默认允许 · 锁屏时直接全屏响起"
                    TaskReminderScheduler.canUseFullScreen(context) ->
                        "已允许 · 锁屏、息屏时也能全屏响铃"
                    else -> "被限制 · 锁屏只会收到通知（点按去允许）"
                }
            ) { remindStatus = openFullScreenSettings(context) }
            MiSettingRow(
                icon = Icons.Rounded.BatteryAlert,
                iconColor = Color(0xFF34C759),
                title = "电池与自启动",
                subtitle = "HyperOS 建议把霜序设为「无限制」，否则闹钟可能被清理"
            ) { remindStatus = openAppDetailSettings(context) }
            MiSettingRow(
                icon = Icons.Rounded.PlayArrow,
                iconColor = Color(0xFF5856D6),
                title = "试响一次（5 秒后）",
                subtitle = "走一遍完整链路：权限 → 通知 → 全屏页"
            ) {
                val at = TaskReminderScheduler.fireTest(context)
                remindStatus = "已排一次试响，约 5 秒后（${android.text.format.DateFormat.format("HH:mm:ss", at)}）"
            }
            MiSettingRow(
                icon = Icons.Rounded.Refresh,
                iconColor = Color(0xFF0A84FF),
                title = "立即重排全部提醒",
                subtitle = "系统清理过闹钟后用这个手动恢复"
            ) {
                HabitReminderScheduler.sync(context, force = true)
                TaskReminderScheduler.sync(context, force = true)
                val habits = vm.todos.value.count { it.isHabit }
                val timed = vm.todos.value.count { it.hasTimedReminder }
                remindStatus = "已重排：$timed 个事项提醒、${vm.todos.value.count { it.hasHabitReminder }} 个打卡提醒（共 $habits 个打卡任务）"
            }
            Text(
                text = "系统闹钟提醒 = 准点闹钟 + 闹钟音量响铃 + 全屏页面。三项权限都开好之后，" +
                    "哪怕手机静音、锁屏、省电模式，也会在设定时间响铃。",
                style = MaterialTheme.typography.bodySmall,
                color = colors.miTextSecondary,
                modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 4.dp)
            )
            if (remindStatus.isNotBlank()) {
                Text(
                    remindStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
            }
        }

        MiGroup(visible = hit("诊断 日志 导出 清理 保留 反馈"), index = 4) {
            MiSettingRow(
                icon = Icons.Rounded.IosShare,
                iconColor = Color(0xFF6C5CE7),
                title = "导出运行日志",
                subtitle = "生成日志文件并分享（微信 / QQ / 邮件）"
            ) {
                val file = AppLog.export(context)
                if (file == null) {
                    logStatus = "导出失败，请稍后重试"
                } else {
                    val shared = AppLog.share(context, file)
                    logStatus = if (shared) "已生成 ${file.name}，请选择发送方式"
                    else "已生成 ${file.name}（未找到可分享的应用）"
                }
                refreshLogUsage()
            }
            MiSettingRow(
                icon = Icons.Rounded.FileDownload,
                iconColor = Color(0xFF34C759),
                title = "保存日志到下载目录",
                subtitle = "下载/霜序/ · 不需要存储权限"
            ) {
                val file = AppLog.export(context)
                val path = file?.let { AppLog.saveToDownloads(context, it) }
                logStatus = if (path != null) "已保存到 $path" else "保存失败（Android 10 以下请用「导出运行日志」分享）"
                refreshLogUsage()
            }
            MiSettingRow(
                icon = Icons.Rounded.BugReport,
                iconColor = Color(0xFFE67E22),
                title = "日志保留期限",
                subtitle = AppLog.describeRetention() + " · 点按切换"
            ) {
                val options = AppLog.RETENTION_OPTIONS
                val current = options.indexOf(prefs.logRetentionDays).let { if (it < 0) 1 else it }
                vm.setLogRetentionDays(options[(current + 1) % options.size])
                logStatus = "保留策略：" + AppLog.describeRetention()
                refreshLogUsage()
            }
            MiSettingRow(
                icon = Icons.Rounded.Timer,
                iconColor = Color(0xFF8E8E93),
                title = "详细日志（排查用）",
                subtitle = if (prefs.logVerbose == true) {
                    "已开启 · 亮屏、刷新等细节都会记录，耗电略增"
                } else {
                    "已关闭 · 平时不记流水账，遇到问题再打开"
                }
            ) {
                vm.setLogVerbose(prefs.logVerbose != true)
                logStatus = if (prefs.logVerbose == true) "详细日志已关闭" else "详细日志已开启，复现问题后再导出"
            }
            MiSettingRow(
                icon = Icons.Rounded.DeleteSweep,
                iconColor = Color(0xFFFF3B30),
                title = "立即清理日志",
                subtitle = logUsage.ifBlank { "按保留期限删除过期文件" }
            ) {
                val removed = AppLog.cleanup("设置页手动清理")
                logStatus = if (removed > 0) "已删除 $removed 个过期日志文件" else "没有需要清理的文件"
                refreshLogUsage()
            }
            if (logStatus.isNotBlank()) {
                Text(
                    logStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
            }
        }

        MiGroup(visible = hit("帮助 教程 导览 新手 功能 说明 怎么用"), index = 7) {
            MiSettingRow(
                icon = Icons.Rounded.MenuBook,
                iconColor = Color(0xFF5856D6),
                title = "功能导览",
                subtitle = "图文说明主要功能；有新功能时会自动补上"
            ) { onOpenTutorial() }
        }

        MiGroup(visible = hit("HyperOS 超级岛 通知 同步"), index = 5) {
            MiSettingRow(
                icon = Icons.Rounded.Notifications,
                iconColor = Color(0xFFFF3B30),
                title = "HyperOS 超级岛",
                subtitle = if (prefs.islandEnabled) "已启用，未开通时自动降级" else "已关闭"
            ) { vm.setIslandEnabled(!prefs.islandEnabled) }
            MiSettingRow(
                icon = Icons.Rounded.Refresh,
                iconColor = Color(0xFF0A84FF),
                title = "同步今日待办到超级岛",
                subtitle = "手动触发一次"
            ) { vm.refreshIsland() }
        }

        MiGroup(visible = hit("交互 数据 触感 拖动 清除"), index = 6) {
            MiSettingRow(
                icon = Icons.Rounded.Vibration,
                iconColor = Color(0xFF9B59D0),
                title = "拖动触感反馈",
                subtitle = if (prefs.hapticFeedback) "已开启" else "已关闭"
            ) { vm.setHapticFeedback(!prefs.hapticFeedback) }
            MiSettingRow(
                icon = Icons.Rounded.Delete,
                iconColor = Color(0xFFFF3B30),
                title = "清除全部已完成事项",
                subtitle = "不可恢复"
            ) { vm.clearCompleted() }
        }

        MiGroup(visible = hit("关于 应用 版本 更新 开源"), index = 7) {
            MiSettingRow(
                icon = Icons.Rounded.Info,
                iconColor = Color(0xFF5AC8FA),
                title = "关于软件",
                subtitle = "版本 ${BuildConfig.VERSION_NAME} · 检查更新 / 开源信息"
            ) { onOpenAbout() }
        }

        // 三键导航条会盖住最后一行，底部按系统导航区让位
        Spacer(Modifier.height(40.dp + nav.bottomSpace))
    }
}

@Composable
private fun MiGroup(visible: Boolean, index: Int = 0, content: @Composable () -> Unit) {
    if (!visible) return
    // 分组依次淡入并轻微上浮：进入设置页时是层次分明的展开，而不是一整块硬切进来。
    // index 决定错峰顺序；系统开启「减弱动态」时直接落到终态，不做位移。
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(index) {
        if (!reduceMotion) {
            delay(30L * index)
            shown = true
        }
    }
    val t by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else NexioMotion.tweenSlow,
        label = "groupIn"
    )
    MiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .graphicsLayer {
                alpha = t
                translationY = (1f - t) * 14.dp.toPx()
                // 入场时从略小尺寸回弹落位，层次更柔和
                val s = 0.985f + 0.015f * t
                scaleX = s
                scaleY = s
            },
        radius = 20.dp
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

// ---------------------------------------------------------------- 权限引导
// 三个「跳系统设置」的动作都返回一句话，交给调用方塞进 remindStatus 里显示，
// 用户点完回来能看到「刚才打开了什么、接下来该做什么」，而不是一脸茫然。

/** 打开「闹钟与提醒」特殊权限页（SCHEDULE_EXACT_ALARM） */
private fun openExactAlarmSettings(context: android.content.Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return "当前系统版本无需单独授权"
    val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        .apply {
            data = android.net.Uri.parse("package:${context.packageName}")
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    return if (runCatching { context.startActivity(intent) }.isSuccess) {
        "已打开「闹钟与提醒」，允许后回到这里，状态会自动变成已授权"
    } else {
        "无法打开授权页，请到 系统设置 → 应用 → 霜序 → 闹钟与提醒 中开启"
    }
}

/** 打开「全屏提醒」开关（Android 14 起才存在） */
private fun openFullScreenSettings(context: android.content.Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return "当前系统版本默认允许全屏提醒，无需设置"
    }
    val intent = android.content.Intent(
        android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT
    ).apply {
        data = android.net.Uri.parse("package:${context.packageName}")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return if (runCatching { context.startActivity(intent) }.isSuccess) {
        "已打开「全屏提醒」，允许后锁屏也能全屏响起"
    } else {
        "无法打开设置页，请到 系统设置 → 应用 → 霜序 → 通知 → 全屏提醒 中允许"
    }
}

/** 打开应用详情页：HyperOS 的「省电策略 / 自启动」入口都在这里 */
private fun openAppDetailSettings(context: android.content.Context): String {
    val intent = android.content.Intent(
        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
    ).apply {
        data = android.net.Uri.parse("package:${context.packageName}")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return if (runCatching { context.startActivity(intent) }.isSuccess) {
        "在「省电策略」里选「无限制」，并允许自启动，闹钟才不会被清理"
    } else {
        "无法打开应用详情页，请手动到系统设置里调整省电策略"
    }
}

@Composable
private fun MiSettingRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalShuangxuColors.current
    // 图标底：从实心高饱和色块改为同色系的柔和浅染（Nexio 设置项的统一语汇）
    val chipBg = iconColor.copy(alpha = if (colors.isDark) 0.24f else 0.13f)
    val chipInk = if (colors.isDark) lerp(iconColor, Color.White, 0.28f) else iconColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(chipBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = chipInk, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.miTextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.miTextSecondary)
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.miTextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}
