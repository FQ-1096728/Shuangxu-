package com.shuangxu.todo.ui.screens

import android.content.Context
import android.os.Build
import com.shuangxu.todo.ui.nexioui.NexioBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.nexioui.NexioOverlayDialog
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.data.AppPrefs
import com.shuangxu.todo.data.BackupManager
import com.shuangxu.todo.data.BackupPayload
import com.shuangxu.todo.reminder.HabitNotification
import com.shuangxu.todo.reminder.HabitReminderScheduler
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.ui.components.AppleGlassSurface
import com.shuangxu.todo.ui.components.EmptyState
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.components.NexioSwitch
import com.shuangxu.todo.ui.components.SoftGlassPageHeader
import com.shuangxu.todo.ui.components.SoftGlassTopChrome
import com.shuangxu.todo.ui.components.rememberGlassHeaderInset
import com.shuangxu.todo.ui.glass.glassBackdropSource
import com.shuangxu.todo.ui.glass.rememberDialogExitTransition
import com.shuangxu.todo.ui.glass.rememberGlassBackdrop
import com.shuangxu.todo.ui.nexioui.NexioSegment
import com.shuangxu.todo.ui.nexioui.NexioSegmentedControl
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixNavMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.SystemNavMode
import kotlinx.coroutines.Job
import com.shuangxu.todo.ui.util.SystemNavState
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.viewmodel.MainViewModel
import com.shuangxu.todo.widget.WidgetRefresh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.NexioPalette
import com.shuangxu.todo.ui.nexioui.NexioSettingRow
import com.shuangxu.todo.ui.nexioui.NexioSlider
import com.shuangxu.todo.ui.nexioui.Card as NexioCard
import com.shuangxu.todo.ui.nexioui.CardExpand
import com.shuangxu.todo.ui.nexioui.SmallTitle
import com.shuangxu.todo.ui.nexioui.SwitchPreference
import com.shuangxu.todo.ui.nexioui.Card
import com.shuangxu.todo.ui.theme.DarkShuangxuColors
import com.shuangxu.todo.ui.theme.LightShuangxuColors
import com.shuangxu.todo.ui.nexioui.NexioDialogCard

private val THEME_LABELS = listOf("跟随系统", "浅色", "深色")

/**
 * 设置一级分类：按用途归类，点击进入二级菜单。
 * 搜索时则不分类直达，匹配项直接平铺在结果里。
 */
private enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconColor: Color
) {
    GENERAL("应用个性化", "深色模式、组件圆角、导航方式与触感", NexioIcons.Palette, NexioPalette.Violet),
    REMINDER("提醒与权限", "系统闹钟联动、通知权限、电池与自启动", NexioIcons.Alarm, NexioPalette.Red),
    WIDGET("桌面与超级岛", "桌面小部件预览刷新与 HyperOS 超级岛", NexioIcons.Widgets, NexioPalette.Green),
    DIAGNOSTIC("数据与诊断", "运行日志、保留期限、清理与数据清除", NexioIcons.BugReport, NexioPalette.Orange)
}

/**
 * 全部设置项。顺序保持与原设置页一致，只按 [category] 拆进各二级菜单。
 * [keywords] 用于搜索时跨分类定位。
 */
private enum class SettingId(
    /** 分类二级菜单归属；null 表示设置首页上的独立入口（功能导览 / 关于软件各占一张独立卡片） */
    val category: SettingsCategory?,
    val title: String,
    val keywords: String,
    val icon: ImageVector,
    val iconColor: Color
) {
    THEME(
        SettingsCategory.GENERAL, "深色模式", "深色 模式 主题 外观 跟随系统 浅色 深色模式 个性化",
        NexioIcons.Palette, NexioPalette.Violet
    ),
    CORNER(
        SettingsCategory.GENERAL, "组件圆角", "组件 圆角 外观 全局 卡片 个性化",
        NexioIcons.Widgets, NexioPalette.Steel
    ),
    NAV_SYSTEM(
        SettingsCategory.GENERAL, "系统导航方式", "系统 导航 方式 手势 三键 全面屏 个性化",
        NexioIcons.Swipe, NexioPalette.Sky
    ),
    HAPTIC(
        SettingsCategory.GENERAL, "拖动触感反馈", "拖动 触感 反馈 震动 震动 交互 触觉",
        NexioIcons.Vibration, NexioPalette.Purple
    ),
    ALARM_PERM(
        SettingsCategory.REMINDER, "闹钟与提醒权限", "闹钟 提醒 权限 系统 准点 响铃",
        NexioIcons.Alarm, NexioPalette.Red
    ),
    NOTIFY_PERM(
        SettingsCategory.REMINDER, "通知权限", "通知 权限 提醒 送达",
        NexioIcons.Notifications, NexioPalette.Amber
    ),
    BATTERY(
        SettingsCategory.REMINDER, "电池与自启动", "电池 自启动 省电 后台 权限",
        NexioIcons.BatteryAlert, NexioPalette.Green
    ),
    TEST_RING(
        SettingsCategory.REMINDER, "试响一次（5 秒后）", "试响 测试 提醒 闹钟",
        NexioIcons.PlayArrow, NexioPalette.Indigo
    ),
    RESYNC(
        SettingsCategory.REMINDER, "立即重排全部提醒", "重排 提醒 恢复 闹钟 同步",
        NexioIcons.Refresh, NexioPalette.Blue
    ),
    WIDGET_PREVIEW(
        SettingsCategory.WIDGET, "桌面小部件", "桌面 小部件 小组件 预览 自检 刷新",
        NexioIcons.Widgets, NexioPalette.Green
    ),
    WIDGET_REFRESH(
        SettingsCategory.WIDGET, "立即刷新桌面小组件", "刷新 小组件 桌面 立即 小部件",
        NexioIcons.Refresh, NexioPalette.Steel
    ),
    ISLAND(
        SettingsCategory.WIDGET, "HyperOS 超级岛", "HyperOS 超级岛 通知 同步",
        NexioIcons.Notifications, NexioPalette.Crimson
    ),
    ISLAND_SYNC(
        SettingsCategory.WIDGET, "同步今日待办到超级岛", "同步 今日 待办 超级岛 HyperOS 手动",
        NexioIcons.Refresh, NexioPalette.Blue
    ),
    EXPORT_LOG(
        SettingsCategory.DIAGNOSTIC, "导出运行日志", "导出 运行 日志 分享 诊断 反馈",
        NexioIcons.IosShare, NexioPalette.Slate
    ),
    SAVE_LOG(
        SettingsCategory.DIAGNOSTIC, "保存日志到下载目录", "保存 日志 下载 目录 诊断",
        NexioIcons.FileDownload, NexioPalette.Green
    ),
    LOG_RETENTION(
        SettingsCategory.DIAGNOSTIC, "日志保留期限", "日志 保留 期限 清理 过期 诊断",
        NexioIcons.BugReport, NexioPalette.Orange
    ),
    VERBOSE_LOG(
        SettingsCategory.DIAGNOSTIC, "详细日志（排查用）", "详细 日志 排查 诊断",
        NexioIcons.Timer, NexioPalette.Gray
    ),
    CLEAN_LOG(
        SettingsCategory.DIAGNOSTIC, "立即清理日志", "清理 日志 立即 过期 诊断",
        NexioIcons.DeleteSweep, NexioPalette.Crimson
    ),
    CLEAR_DONE(
        SettingsCategory.DIAGNOSTIC, "清除全部已完成事项", "清除 全部 已完成 事项 数据",
        NexioIcons.Delete, NexioPalette.Crimson
    ),
    BACKUP_EXPORT(
        SettingsCategory.DIAGNOSTIC, "备份全部数据", "备份 导出 全部 数据 待办 笔记 本地 文件 恢复",
        NexioIcons.Backup, NexioPalette.Green
    ),
    BACKUP_RESTORE(
        SettingsCategory.DIAGNOSTIC, "从备份恢复", "恢复 导入 备份 数据 待办 笔记 本地 文件",
        NexioIcons.SettingsBackupRestore, NexioPalette.Amber
    ),
    TUTORIAL(
        null, "功能导览", "功能 导览 教程 帮助 新手 说明 怎么用",
        NexioIcons.MenuBook, NexioPalette.Indigo
    ),
    ABOUT_APP(
        null, "关于软件", "关于 软件 应用 版本 更新 开源 检查更新",
        NexioIcons.Info, NexioPalette.Teal
    );

    fun matches(query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return title.contains(q, ignoreCase = true) ||
            keywords.contains(q, ignoreCase = true) ||
            category?.title?.contains(q, ignoreCase = true) == true
    }
}

/** 设置页内跨分类共享的界面状态（搜索、当前二级菜单、展开项与操作反馈） */
private class SettingsUiState(initialRadius: Int) {
    var search by mutableStateOf("")
    var category by mutableStateOf<SettingsCategory?>(null)
    var showWidgetPreview by mutableStateOf(false)
    var showThemeOptions by mutableStateOf(false)
    var showRadius by mutableStateOf(false)
    var radius by mutableFloatStateOf(initialRadius.toFloat())
    var navStatus by mutableStateOf("")
    var remindStatus by mutableStateOf("")
    var logStatus by mutableStateOf("")
    var logUsage by mutableStateOf("")
    var backupStatus by mutableStateOf("")
    var backupError by mutableStateOf(false)
    var backupBusy by mutableStateOf(false)
    var pendingRestore by mutableStateOf<BackupPayload?>(null)
}

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onOpenTutorial: () -> Unit = {}
) {
    val colors = LocalShuangxuColors.current
    val prefs by vm.prefs.collectAsState()
    val context = LocalContext.current
    val nav = rememberSystemNav()
    val state = remember { SettingsUiState(prefs.cornerRadius) }
    val scope = rememberCoroutineScope()

    fun refreshLogUsage() {
        state.logUsage = "占用 ${AppLog.sizeText(context)} · ${AppLog.fileCount(context)} 个文件"
    }

    LaunchedEffect(Unit) { refreshLogUsage() }

    fun leaveCategory() {
        state.category = null
        // 离开分类时收起展开项：下次进来是干净的列表，不会带着上次展开的控件
        state.showThemeOptions = false
        state.showRadius = false
    }

    val reduceMotion = LocalReduceMotion.current
    // 「桌面小部件」预览页：进入自尾部整屏滑入（500ms NavProgrammaticEasing），
    // 返回沿同一条曲线滑回原位后再卸载；previewMounted 控制是否仍在树上，
    // previewReveal 只在 graphicsLayer 里读取，不触发逐帧重组。
    var previewMounted by remember { mutableStateOf(false) }
    var previewExit by remember { mutableStateOf(false) }
    val previewReveal by animateFloatAsState(
        targetValue = if (previewMounted && !previewExit) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixNavMotion.programmaticTween(),
        finishedListener = { v ->
            if (previewExit && v <= 0.0005f) {
                state.showWidgetPreview = false
                previewMounted = false
                previewExit = false
            }
        },
        label = "miuix-preview-reveal"
    )
    LaunchedEffect(state.showWidgetPreview) {
        if (state.showWidgetPreview) {
            previewExit = false
            previewMounted = true
        }
    }
    fun closeWidgetPreview() {
        if (!state.showWidgetPreview || previewExit) return
        if (reduceMotion) {
            state.showWidgetPreview = false
            previewMounted = false
            previewExit = false
            return
        }
        // 退场动画进行中保持挂载，滑出到位后在 finishedListener 里卸载；重复返回由 previewExit 拦截
        previewExit = true
    }

    // 预览页 / 二级菜单各自的返回键优先于退出设置页
    NexioBackHandler(enabled = state.showWidgetPreview || state.category != null) {
        when {
            state.showWidgetPreview -> closeWidgetPreview()
            else -> leaveCategory()
        }
    }

    val backdrop = rememberGlassBackdrop()
    val headerInset = rememberGlassHeaderInset()

    // 二级分类页转场：首页层常驻底层，分类页作为「不透明上层」整屏自右滑入 / 滑出。
    // 之前用 AnimatedContent 在同一个滚动容器里做双页滑动，两页背景透明、同框叠加导致切换时文字重叠；
    // 这里改成上下两层，分类页带实色底，切页时旧页只会被完全盖住，不会透出来。
    var activeCategory by remember { mutableStateOf(state.category) }
    var pageReveal by remember { mutableFloatStateOf(if (state.category == null) 0f else 1f) }
    var pageJob by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(state.category) {
        val target = state.category
        pageJob?.cancel()
        if (target == null) {
            if (activeCategory == null) return@LaunchedEffect
            if (reduceMotion) {
                pageReveal = 0f
                activeCategory = null
            } else {
                // 返回：从当前露出比例（哪怕进场被打断在半途）沿同一曲线滑回屏外，落位后再卸下分类页
                pageJob = launch {
                    Animatable(pageReveal).animateTo(
                        targetValue = 0f,
                        animationSpec = MiuixNavMotion.programmaticTween<Float>()
                    ) { pageReveal = value }
                    activeCategory = null
                }
            }
        } else {
            if (activeCategory == target && pageReveal >= 0.999f) return@LaunchedEffect
            val switching = activeCategory != target
            activeCategory = target
            if (reduceMotion) {
                pageReveal = 1f
            } else {
                // 同类目退场途中再进入：从当前比例接着推进，不跳回 0；换成别的类目才从屏外重新滑入
                if (switching) pageReveal = 0f
                pageJob = launch {
                    Animatable(pageReveal).animateTo(
                        targetValue = 1f,
                        animationSpec = MiuixNavMotion.programmaticTween<Float>()
                    ) { pageReveal = value }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // 内容层录进采样源：列表从玻璃顶栏下面滚过时被渐进模糊
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassBackdropSource(backdrop)
        ) {
            // 首页层：进入二级分类时向左视差 25% 并轻微淡出（MiuixDefault 被覆盖页），
            // 返回时回到原位；自身的滚动位置在进出分类后保持不变。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = -size.width * MiuixNavMotion.CoveredParallaxFraction * pageReveal
                        alpha = 1f - MiuixNavMotion.CoveredAlphaFalloff * pageReveal
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(headerInset + 4.dp))
                    SettingsRoot(
                        state = state,
                        prefs = prefs,
                        vm = vm,
                        context = context,
                        nav = nav,
                        onOpenAbout = onOpenAbout,
                        onOpenTutorial = onOpenTutorial,
                        onRefreshLogUsage = ::refreshLogUsage
                    )
                    // 三键导航条会盖住最后一行，底部按系统导航区让位
                    Spacer(Modifier.height(40.dp + nav.bottomSpace))
                }
            }
            // 二级分类页：不透明底 + 自右整屏滑入（500ms NavProgrammaticEasing），
            // 返回时向右滑出；独立滚动状态，每次进入都从顶部开始。
            activeCategory?.let { category ->
                key(category) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = size.width * (1f - pageReveal)
                            }
                            .background(colors.background)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Spacer(Modifier.height(headerInset + 4.dp))
                            SettingsCategoryPage(
                                category = category,
                                state = state,
                                prefs = prefs,
                                vm = vm,
                                context = context,
                                nav = nav,
                                onOpenAbout = onOpenAbout,
                                onOpenTutorial = onOpenTutorial,
                                onRefreshLogUsage = ::refreshLogUsage
                            )
                            Spacer(Modifier.height(40.dp + nav.bottomSpace))
                        }
                    }
                }
            }
        }

        // 与主页顶栏同一套渐进模糊柔光玻璃，二级页面切换时视觉连续
        SoftGlassTopChrome(
            backdrop = backdrop,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            SoftGlassPageHeader(
                title = state.category?.title ?: "设置",
                onBack = {
                    if (state.category != null) leaveCategory() else onBack()
                }
            )
        }

        // 「桌面小部件」预览页：不透明独立一层叠在设置之上，进入 / 返回沿同一曲线整屏横移；
        // 下层设置分类页始终保留，滑出时直接露出原页面，不会闪回主页、也不丢滚动位置
        if (previewMounted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = (1f - previewReveal) * size.width }
                    .background(colors.background)
                    .clickable(interactionSource = null, indication = null) {}
            ) {
                WidgetPreviewScreen(onBack = ::closeWidgetPreview)
            }
        }
    }

    // 选中备份文件后先弹确认：列出备份内容与替换后果，确认后才真正写入
    state.pendingRestore?.let { backup ->
        RestoreBackupConfirmDialog(
            backup = backup,
            busy = state.backupBusy,
            onDismiss = {
                if (!state.backupBusy) {
                    state.pendingRestore = null
                    state.backupStatus = "已取消恢复，当前数据未改动"
                    state.backupError = false
                }
            },
            onConfirm = {
                if (!state.backupBusy) {
                    state.backupBusy = true
                    state.backupStatus = "正在恢复备份…"
                    state.backupError = false
                    scope.launch {
                        val result = runCatching { BackupManager.restore(context, backup) }
                        state.backupBusy = false
                        state.pendingRestore = null
                        result.onSuccess { summary ->
                            state.backupStatus =
                                "已恢复 ${summary.todoCount} 条待办、${summary.noteCount} 条笔记" +
                                    "（备份时间 ${BackupManager.formatTime(backup.exportedAt)}）"
                            state.backupError = false
                        }.onFailure { e ->
                            state.backupStatus = "恢复失败：${e.message ?: "写入本地数据时出错"}"
                            state.backupError = true
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsRoot(
    state: SettingsUiState,
    prefs: AppPrefs,
    vm: MainViewModel,
    context: Context,
    nav: SystemNavState,
    onOpenAbout: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRefreshLogUsage: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        // 搜索胶囊：与主页浮动层同款玻璃表面（无采样源，静态云母质感）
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
                Icon(
                    NexioIcons.Search,
                    contentDescription = null,
                    tint = colors.miTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = state.search,
                    onValueChange = { state.search = it },
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(fontSize = NexioTheme.textStyles.field.fontSize, color = colors.miTextPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (state.search.isEmpty()) Text("搜索设置项", color = colors.miTextSecondary, fontSize = NexioTheme.textStyles.field.fontSize)
                        else inner()
                    }
                )
                if (state.search.isNotEmpty()) {
                    val clearInteraction = remember { MutableInteractionSource() }
                    val clearScale = rememberNexioPressScale(clearInteraction, 0.85f)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = clearScale
                                scaleY = clearScale
                            }
                            .size(28.dp)
                            .clip(NexioCapsuleShape)
                            .clickable(
                                interactionSource = clearInteraction,
                                indication = LocalIndication.current
                            ) { state.search = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            NexioIcons.Close,
                            contentDescription = "清除搜索",
                            tint = colors.miTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val query = state.search.trim()
        if (query.isEmpty()) {
            Text(
                text = "按分类管理",
                style = MaterialTheme.typography.titleSmall,
                color = colors.miTextSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
            MiGroup(visible = true, index = 1) {
                SettingsCategory.entries.forEach { category ->
                    val count = SettingId.entries.count { it.category == category }
                    MiSettingRow(
                        icon = category.icon,
                        iconColor = category.iconColor,
                        title = category.title,
                        subtitle = category.subtitle,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$count 项",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textTertiary
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    NexioIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.miTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    ) {
                        state.showThemeOptions = false
                        state.showRadius = false
                        state.category = category
                    }
                }
            }
            // 「功能导览」与「关于软件」拆成两个独立入口，各自一张卡片、各自打开独立页面
            listOf(SettingId.TUTORIAL, SettingId.ABOUT_APP).forEachIndexed { index, id ->
                MiGroup(visible = true, index = index + 2) {
                    SettingRow(
                        id = id,
                        state = state,
                        prefs = prefs,
                        vm = vm,
                        context = context,
                        nav = nav,
                        onOpenAbout = onOpenAbout,
                        onOpenTutorial = onOpenTutorial,
                        onRefreshLogUsage = onRefreshLogUsage
                    )
                }
            }
            Text(
                text = "共 ${SettingId.entries.size} 项设置 · 点分类进入二级菜单，顶部搜索可直接定位",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            return@Column
        }

        // 搜索态：跨分类平铺匹配项，并保留每项完整的展开 / 点击能力
        val matched = SettingId.entries.filter { it.matches(query) }
        if (matched.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                EmptyState(
                    text = "没有找到匹配「$query」的设置项",
                    icon = NexioIcons.Search
                )
            }
            return@Column
        }

        Text(
            text = "搜索结果 · ${matched.size} 项",
            style = MaterialTheme.typography.titleSmall,
            color = colors.miTextSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
        )
        SettingsCategory.entries.forEachIndexed { index, category ->
            val items = matched.filter { it.category == category }
            if (items.isNotEmpty()) {
                Text(
                    text = "${category.title} · ${items.size} 项",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 1.dp)
                )
                MiGroup(visible = true, index = index + 1) {
                    items.forEach { id ->
                        SettingRow(
                            id = id,
                            state = state,
                            prefs = prefs,
                            vm = vm,
                            context = context,
                            nav = nav,
                            onOpenAbout = onOpenAbout,
                            onOpenTutorial = onOpenTutorial,
                            onRefreshLogUsage = onRefreshLogUsage
                        )
                    }
                    SettingsGroupFooter(category = category, state = state)
                }
            }
        }
        // 独立入口（功能导览 / 关于软件）在搜索结果里也各自独立成卡，不合并成一组
        val standalone = matched.filter { it.category == null }
        standalone.forEachIndexed { index, id ->
            MiGroup(visible = true, index = SettingsCategory.entries.size + index + 1) {
                SettingRow(
                    id = id,
                    state = state,
                    prefs = prefs,
                    vm = vm,
                    context = context,
                    nav = nav,
                    onOpenAbout = onOpenAbout,
                    onOpenTutorial = onOpenTutorial,
                    onRefreshLogUsage = onRefreshLogUsage
                )
            }
        }
    }
}

/**
 * 「应用个性化」二级页 —— 按参考项目 NexioSchedule 的个性化页（PreferenceSettingsScreen）样式重排：
 * 顶部是并排的浅色 / 深色预览框（选中项蓝色连续描边），下接「自动切换深色模式」开关卡片，
 * 再用小标题分组「应用设置」（组件圆角、系统导航方式、拖动触感反馈）。
 * 功能与原来完全一致：预览框点选浅色 / 深色，开关控制是否跟随系统。
 */
@Composable
private fun PersonalizationPage(
    state: SettingsUiState,
    prefs: AppPrefs,
    vm: MainViewModel,
    context: Context,
    nav: SystemNavState,
    onOpenAbout: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRefreshLogUsage: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (prefs.themeMode) {
        2 -> true
        1 -> false
        else -> systemDark
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        // 深浅色预览框：与 Nexio 个性化页同一个布局（等高方框 + 下方文字标签）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ThemePreviewChoice(
                label = "浅色模式",
                dark = false,
                selected = !effectiveDark,
                modifier = Modifier.weight(1f),
                onClick = {
                    // 自动模式下点了与当前系统一致的那个框，保持自动不变
                    if (prefs.themeMode == 0 && !systemDark) return@ThemePreviewChoice
                    vm.setThemeMode(1)
                }
            )
            ThemePreviewChoice(
                label = "深色模式",
                dark = true,
                selected = effectiveDark,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (prefs.themeMode == 0 && systemDark) return@ThemePreviewChoice
                    vm.setThemeMode(2)
                }
            )
        }

        MiGroup(visible = true, index = 1) {
            SwitchPreference(
                checked = prefs.themeMode == 0,
                onCheckedChange = { on -> vm.setThemeMode(if (on) 0 else 1) },
                title = "自动切换深色模式",
                summary = if (prefs.themeMode == 0) {
                    "已跟随系统深浅色自动切换"
                } else {
                    "已关闭 · 手动选择浅色或深色"
                }
            )
        }

        SettingsSmallTitle("应用设置")
        MiGroup(visible = true, index = 2) {
            SettingRow(
                id = SettingId.CORNER,
                state = state,
                prefs = prefs,
                vm = vm,
                context = context,
                nav = nav,
                onOpenAbout = onOpenAbout,
                onOpenTutorial = onOpenTutorial,
                onRefreshLogUsage = onRefreshLogUsage
            )
            SettingRow(
                id = SettingId.NAV_SYSTEM,
                state = state,
                prefs = prefs,
                vm = vm,
                context = context,
                nav = nav,
                onOpenAbout = onOpenAbout,
                onOpenTutorial = onOpenTutorial,
                onRefreshLogUsage = onRefreshLogUsage
            )
            // 触感反馈在 Nexio 里是 SwitchPreference：无图标、标题 + 摘要、右侧开关
            SwitchPreference(
                checked = prefs.hapticFeedback,
                onCheckedChange = { vm.setHapticFeedback(it) },
                title = "拖动触感反馈",
                summary = if (prefs.hapticFeedback) "已开启" else "已关闭"
            )
        }
    }
}

/** NexioUI `SmallTitle`：分组小标题，14sp SemiBold、灰蓝字色、12dp 水平留白。 */
@Composable
private fun SettingsSmallTitle(text: String) {
    Box(modifier = Modifier.padding(start = 16.dp)) {
        SmallTitle(text = text)
    }
}

/** 个性化页的主题预览框：选中时外圈 3dp 强调色连续圆角描边，内部 20dp 圆角迷你界面预览。 */
@Composable
private fun ThemePreviewChoice(
    label: String,
    dark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.97f)
    val borderShape = remember { NexioCornerShape(26.dp) }
    val previewShape = remember { NexioCornerShape(20.dp) }
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 3.dp,
                    color = if (selected) colors.accent else Color.Transparent,
                    shape = borderShape
                )
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(previewShape)
            ) {
                ThemePreviewArt(dark = dark)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = NexioTheme.textStyles.label,
            color = if (selected) colors.accent else colors.miTextSecondary,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

/** 迷你界面预览：按霜序的顶栏 / 卡片 / 底部胶囊与加号圆钮画一张示意。 */
@Composable
private fun ThemePreviewArt(dark: Boolean) {
    val scheme = if (dark) DarkShuangxuColors else LightShuangxuColors
    val bg = scheme.background
    val card = scheme.miCard
    val ink = scheme.textPrimary
    val sub = scheme.textSecondary
    val accent = scheme.accent
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        fun rr(color: Color, l: Float, t: Float, rw: Float, rh: Float, rad: Float) {
            drawRoundRect(
                color = color,
                topLeft = Offset(w * l, h * t),
                size = Size(w * rw, h * rh),
                cornerRadius = CornerRadius(w * rad, w * rad)
            )
        }
        drawRect(bg)
        // 顶栏：标题 + 日期
        rr(ink, 0.12f, 0.085f, 0.34f, 0.052f, 0.026f)
        rr(sub, 0.12f, 0.155f, 0.22f, 0.03f, 0.015f)
        // 主卡片：勾选圆 + 标题 + 备注
        rr(card, 0.08f, 0.228f, 0.84f, 0.25f, 0.085f)
        rr(accent, 0.145f, 0.287f, 0.105f, 0.105f, 0.0525f)
        rr(ink.copy(alpha = 0.88f), 0.285f, 0.29f, 0.36f, 0.038f, 0.019f)
        rr(sub, 0.285f, 0.355f, 0.24f, 0.028f, 0.014f)
        // 次卡片
        rr(card, 0.08f, 0.535f, 0.84f, 0.17f, 0.07f)
        rr(sub, 0.15f, 0.585f, 0.16f, 0.085f, 0.0425f)
        rr(ink.copy(alpha = 0.75f), 0.34f, 0.59f, 0.4f, 0.032f, 0.016f)
        rr(sub, 0.34f, 0.645f, 0.24f, 0.026f, 0.013f)
        // 底部导航胶囊 + 加号圆钮
        rr(card, 0.08f, 0.79f, 0.62f, 0.115f, 0.0575f)
        rr(accent, 0.125f, 0.818f, 0.21f, 0.058f, 0.029f)
        rr(sub, 0.375f, 0.833f, 0.1f, 0.03f, 0.015f)
        rr(sub.copy(alpha = 0.7f), 0.52f, 0.833f, 0.1f, 0.03f, 0.015f)
        rr(accent, 0.75f, 0.79f, 0.17f, 0.115f, 0.085f)
        drawCircle(
            color = Color.White,
            radius = w * 0.018f,
            center = Offset(w * 0.835f, h * 0.8475f)
        )
    }
}

@Composable
private fun SettingsCategoryPage(
    category: SettingsCategory,
    state: SettingsUiState,
    prefs: AppPrefs,
    vm: MainViewModel,
    context: Context,
    nav: SystemNavState,
    onOpenAbout: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRefreshLogUsage: () -> Unit
) {
    if (category == SettingsCategory.GENERAL) {
        PersonalizationPage(
            state = state,
            prefs = prefs,
            vm = vm,
            context = context,
            nav = nav,
            onOpenAbout = onOpenAbout,
            onOpenTutorial = onOpenTutorial,
            onRefreshLogUsage = onRefreshLogUsage
        )
        return
    }
    val colors = LocalShuangxuColors.current
    val entries = SettingId.entries.filter { it.category == category }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.miTextSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
        )
        MiGroup(visible = true, index = 1) {
            entries.forEach { id ->
                SettingRow(
                    id = id,
                    state = state,
                    prefs = prefs,
                    vm = vm,
                    context = context,
                    nav = nav,
                    onOpenAbout = onOpenAbout,
                    onOpenTutorial = onOpenTutorial,
                    onRefreshLogUsage = onRefreshLogUsage
                )
            }
            SettingsGroupFooter(category = category, state = state)
        }
        Text(
            text = "共 ${entries.size} 项 · 点左上角返回可切换其他分类",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
    }
}

/** 分类操作反馈：提醒权限操作、诊断日志操作的一句话结果集中显示在分组卡片底部 */
@Composable
private fun SettingsGroupFooter(category: SettingsCategory, state: SettingsUiState) {
    val colors = LocalShuangxuColors.current
    when (category) {
        SettingsCategory.REMINDER -> {
            Text(
                text = "事项提醒会联动系统闹钟：到点由系统准时唤醒，并在状态栏显示正在响的闹钟。" +
                    "把「闹钟与提醒」和通知权限开好后，静音、锁屏、省电模式下也会按闹钟音量响铃；" +
                    "修改时间会自动更新提醒，完成或删除会自动取消。",
                style = MaterialTheme.typography.bodySmall,
                color = colors.miTextSecondary,
                modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 4.dp)
            )
            if (state.remindStatus.isNotBlank()) {
                Text(
                    state.remindStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
            }
        }
        SettingsCategory.DIAGNOSTIC -> {
            if (state.logStatus.isNotBlank()) {
                Text(
                    state.logStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
            }
            if (state.backupStatus.isNotBlank()) {
                Text(
                    state.backupStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.backupError) colors.danger else colors.miTextSecondary,
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
            }
        }
        else -> Unit
    }
}

/**
 * 单个设置项：沿用原有的 MiSettingRow 与全部原有行为（开关、展开控件、跳系统设置、
 * 导出日志等），只把各自的副标题与反馈文案原样搬过来，不删改任何设置能力。
 */
@Composable
private fun SettingRow(
    id: SettingId,
    state: SettingsUiState,
    prefs: AppPrefs,
    vm: MainViewModel,
    context: Context,
    nav: SystemNavState,
    onOpenAbout: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRefreshLogUsage: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    when (id) {
        SettingId.THEME -> {
            MiSettingRow(
                icon = NexioIcons.Palette,
                iconColor = NexioPalette.Violet,
                title = "深色模式",
                subtitle = THEME_LABELS.getOrNull(prefs.themeMode) ?: "跟随系统"
            ) { state.showThemeOptions = !state.showThemeOptions }
            AnimatedVisibility(
                visible = state.showThemeOptions,
                enter = miuixMorphEnter(reduceMotion),
                exit = miuixMorphExit(reduceMotion)
            ) {
                NexioSegmentedControl(
                    options = THEME_LABELS.map { NexioSegment(it) },
                    selectedIndex = prefs.themeMode.coerceIn(0, THEME_LABELS.lastIndex),
                    onSelect = { vm.setThemeMode(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    height = 40.dp,
                    cornerRadius = 14.dp
                )
            }
        }

        SettingId.CORNER -> {
            MiSettingRow(
                icon = NexioIcons.Widgets,
                iconColor = NexioPalette.Steel,
                title = "组件圆角",
                subtitle = "${prefs.cornerRadius} dp · 全局生效"
            ) { state.showRadius = !state.showRadius }
            AnimatedVisibility(
                visible = state.showRadius,
                enter = miuixMorphEnter(reduceMotion),
                exit = miuixMorphExit(reduceMotion)
            ) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                    NexioSlider(
                        value = state.radius,
                        onValueChange = { state.radius = it },
                        onValueChangeFinished = { vm.setCornerRadius(state.radius.toInt()) },
                        valueRange = 4f..40f
                    )
                }
            }
        }

        SettingId.NAV_SYSTEM -> {
            MiSettingRow(
                icon = NexioIcons.Swipe,
                iconColor = NexioPalette.Sky,
                title = "系统导航方式",
                subtitle = if (nav.mode == SystemNavMode.ThreeButton)
                    "已自动适配 · 经典导航键" else "已自动适配 · 全面屏手势"
            ) {
                state.navStatus = "当前 ${nav.detail}；切换导航方式后自动重算，无需重启"
            }
            if (state.navStatus.isNotBlank()) {
                Text(
                    state.navStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
            }
        }

        SettingId.HAPTIC -> {
            MiSettingRow(
                icon = NexioIcons.Vibration,
                iconColor = NexioPalette.Purple,
                title = "拖动触感反馈",
                subtitle = if (prefs.hapticFeedback) "已开启" else "已关闭"
            ) { vm.setHapticFeedback(!prefs.hapticFeedback) }
        }

        SettingId.ALARM_PERM -> {
            MiSettingRow(
                icon = NexioIcons.Alarm,
                iconColor = NexioPalette.Red,
                title = "闹钟与提醒权限",
                subtitle = if (TaskReminderScheduler.canScheduleExact(context)) {
                    "已授权 · 提醒可联动系统闹钟准点响铃"
                } else {
                    "未授权 · 提醒可能晚几分钟（点按去开启）"
                }
            ) { state.remindStatus = openExactAlarmSettings(context) }
        }

        SettingId.NOTIFY_PERM -> {
            MiSettingRow(
                icon = NexioIcons.Notifications,
                iconColor = NexioPalette.Amber,
                title = "通知权限",
                subtitle = if (HabitNotification.canPost(context)) "已开启，打卡提醒可以送达" else "未开启，提醒不会显示（点按去开启）"
            ) {
                val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
                    .onFailure { state.remindStatus = "无法打开通知设置，请到系统设置里手动开启" }
            }
        }

        SettingId.BATTERY -> {
            MiSettingRow(
                icon = NexioIcons.BatteryAlert,
                iconColor = NexioPalette.Green,
                title = "电池与自启动",
                subtitle = "HyperOS 建议把霜序设为「无限制」，否则闹钟可能被清理"
            ) { state.remindStatus = openAppDetailSettings(context) }
        }

        SettingId.TEST_RING -> {
            MiSettingRow(
                icon = NexioIcons.PlayArrow,
                iconColor = NexioPalette.Indigo,
                title = "试响一次（5 秒后）",
                subtitle = "走一遍完整链路：权限 → 系统闹钟 → 通知"
            ) {
                val at = TaskReminderScheduler.fireTest(context)
                state.remindStatus = "已排一次试响，约 5 秒后（${android.text.format.DateFormat.format("HH:mm:ss", at)}）"
            }
        }

        SettingId.RESYNC -> {
            MiSettingRow(
                icon = NexioIcons.Refresh,
                iconColor = NexioPalette.Blue,
                title = "立即重排全部提醒",
                subtitle = "系统清理过闹钟后用这个手动恢复"
            ) {
                HabitReminderScheduler.sync(context, force = true)
                TaskReminderScheduler.sync(context, force = true)
                val habits = vm.todos.value.count { it.isHabit }
                val timed = vm.todos.value.count { it.hasTimedReminder }
                state.remindStatus = "已重排：$timed 个事项提醒、${vm.todos.value.count { it.hasHabitReminder }} 个打卡提醒（共 $habits 个打卡任务）"
            }
        }

        SettingId.WIDGET_PREVIEW -> {
            MiSettingRow(
                icon = NexioIcons.Widgets,
                iconColor = NexioPalette.Green,
                title = "桌面小部件",
                subtitle = "速览 / 清单 / 全景 · 真实预览 + 自检"
            ) { state.showWidgetPreview = true }
        }

        SettingId.WIDGET_REFRESH -> {
            MiSettingRow(
                icon = NexioIcons.Refresh,
                iconColor = NexioPalette.Steel,
                title = "立即刷新桌面小组件",
                subtitle = WidgetRefresh.describe(context)
            ) {
                WidgetRefresh.updateAll(context, "设置页手动刷新")
                state.logStatus = "已推送刷新：" + WidgetRefresh.describe(context)
                onRefreshLogUsage()
            }
        }

        SettingId.ISLAND -> {
            MiSettingRow(
                icon = NexioIcons.Notifications,
                iconColor = NexioPalette.Crimson,
                title = "HyperOS 超级岛",
                subtitle = if (prefs.islandEnabled) "已启用，未开通时自动降级" else "已关闭"
            ) { vm.setIslandEnabled(!prefs.islandEnabled) }
        }

        SettingId.ISLAND_SYNC -> {
            MiSettingRow(
                icon = NexioIcons.Refresh,
                iconColor = NexioPalette.Blue,
                title = "同步今日待办到超级岛",
                subtitle = "手动触发一次"
            ) { vm.refreshIsland() }
        }

        SettingId.EXPORT_LOG -> {
            MiSettingRow(
                icon = NexioIcons.IosShare,
                iconColor = NexioPalette.Slate,
                title = "导出运行日志",
                subtitle = "生成日志文件并分享（微信 / QQ / 邮件）"
            ) {
                val file = AppLog.export(context)
                if (file == null) {
                    state.logStatus = "导出失败，请稍后重试"
                } else {
                    val shared = AppLog.share(context, file)
                    state.logStatus = if (shared) "已生成 ${file.name}，请选择发送方式"
                    else "已生成 ${file.name}（未找到可分享的应用）"
                }
                onRefreshLogUsage()
            }
        }

        SettingId.SAVE_LOG -> {
            MiSettingRow(
                icon = NexioIcons.FileDownload,
                iconColor = NexioPalette.Green,
                title = "保存日志到下载目录",
                subtitle = "下载/霜序/ · 不需要存储权限"
            ) {
                val file = AppLog.export(context)
                val path = file?.let { AppLog.saveToDownloads(context, it) }
                state.logStatus = if (path != null) "已保存到 $path" else "保存失败（Android 10 以下请用「导出运行日志」分享）"
                onRefreshLogUsage()
            }
        }

        SettingId.LOG_RETENTION -> {
            MiSettingRow(
                icon = NexioIcons.BugReport,
                iconColor = NexioPalette.Orange,
                title = "日志保留期限",
                subtitle = AppLog.describeRetention() + " · 点按切换"
            ) {
                val options = AppLog.RETENTION_OPTIONS
                val current = options.indexOf(prefs.logRetentionDays).let { if (it < 0) 1 else it }
                vm.setLogRetentionDays(options[(current + 1) % options.size])
                state.logStatus = "保留策略：" + AppLog.describeRetention()
                onRefreshLogUsage()
            }
        }

        SettingId.VERBOSE_LOG -> {
            MiSettingRow(
                icon = NexioIcons.Timer,
                iconColor = NexioPalette.Gray,
                title = "详细日志（排查用）",
                subtitle = if (prefs.logVerbose == true) {
                    "已开启 · 亮屏、刷新等细节都会记录，耗电略增"
                } else {
                    "已关闭 · 平时不记流水账，遇到问题再打开"
                }
            ) {
                vm.setLogVerbose(prefs.logVerbose != true)
                state.logStatus = if (prefs.logVerbose == true) "详细日志已关闭" else "详细日志已开启，复现问题后再导出"
            }
        }

        SettingId.CLEAN_LOG -> {
            MiSettingRow(
                icon = NexioIcons.DeleteSweep,
                iconColor = NexioPalette.Crimson,
                title = "立即清理日志",
                subtitle = state.logUsage.ifBlank { "按保留期限删除过期文件" }
            ) {
                val removed = AppLog.cleanup("设置页手动清理")
                state.logStatus = if (removed > 0) "已删除 $removed 个过期日志文件" else "没有需要清理的文件"
                onRefreshLogUsage()
            }
        }

        SettingId.CLEAR_DONE -> {
            MiSettingRow(
                icon = NexioIcons.Delete,
                iconColor = NexioPalette.Crimson,
                title = "清除全部已完成事项",
                subtitle = "不可恢复"
            ) { vm.clearCompleted() }
        }

        SettingId.BACKUP_EXPORT -> {
            // 系统文件选择器：用户自己挑保存位置，不需要额外存储权限。
            // 备份内容在拿到保存位置之后才生成，避免在进程/页面重建时丢失待写入的草稿。
            val backupScope = rememberCoroutineScope()
            val createBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                state.backupBusy = false
                if (uri == null) {
                    state.backupStatus = "已取消备份"
                    state.backupError = false
                } else {
                    state.backupBusy = true
                    state.backupError = false
                    state.backupStatus = "正在写入备份文件…"
                    backupScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val draft = BackupManager.createBackup(context)
                                BackupManager.writeToUri(context, uri, draft.json)
                                draft
                            }
                        }
                        state.backupBusy = false
                        result.onSuccess { draft ->
                            state.backupStatus =
                                "已导出备份：${draft.todoCount} 条待办、${draft.noteCount} 条笔记"
                            state.backupError = false
                            AppLog.i("Backup", "已导出备份：${draft.todoCount} 条待办、${draft.noteCount} 条笔记")
                        }.onFailure { e ->
                            state.backupStatus = "备份失败：${e.message ?: "写入备份文件时出错"}"
                            state.backupError = true
                            AppLog.e("Backup", "写入备份文件失败", e)
                        }
                    }
                }
            }
            MiSettingRow(
                icon = NexioIcons.Backup,
                iconColor = NexioPalette.Green,
                title = "备份全部数据",
                subtitle = "把全部待办与笔记导出为本地备份文件（JSON）"
            ) {
                if (!state.backupBusy) {
                    state.backupBusy = true
                    state.backupError = false
                    state.backupStatus = "请选择备份保存位置…"
                    runCatching { createBackupLauncher.launch(BackupManager.suggestFileName()) }
                        .onFailure { e ->
                            state.backupBusy = false
                            state.backupStatus = "无法打开文件选择器：${e.message ?: "请稍后重试"}"
                            state.backupError = true
                        }
                }
            }
        }

        SettingId.BACKUP_RESTORE -> {
            val restoreScope = rememberCoroutineScope()
            val openBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                state.backupBusy = false
                if (uri == null) {
                    state.backupStatus = "已取消选择备份文件"
                    state.backupError = false
                } else {
                    state.backupBusy = true
                    state.backupError = false
                    state.backupStatus = "正在读取备份文件…"
                    restoreScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching { BackupManager.readFromUri(context, uri) }
                        }
                        state.backupBusy = false
                        result.onSuccess { payload ->
                            state.backupStatus = ""
                            state.backupError = false
                            // 不直接写入：先交给根布局弹确认框
                            state.pendingRestore = payload
                        }.onFailure { e ->
                            state.backupStatus = e.message ?: "无法读取备份文件"
                            state.backupError = true
                            AppLog.w("Backup", "读取备份失败：${e.message}")
                        }
                    }
                }
            }
            MiSettingRow(
                icon = NexioIcons.SettingsBackupRestore,
                iconColor = NexioPalette.Amber,
                title = "从备份恢复",
                subtitle = "选择本地备份文件，用其内容替换当前全部数据"
            ) {
                if (!state.backupBusy) {
                    state.backupBusy = true
                    state.backupError = false
                    state.backupStatus = "请选择要恢复的备份文件…"
                    runCatching {
                        openBackupLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream")
                        )
                    }.onFailure { e ->
                        state.backupBusy = false
                        state.backupStatus = "无法打开文件选择器：${e.message ?: "请稍后重试"}"
                        state.backupError = true
                    }
                }
            }
        }

        SettingId.TUTORIAL -> {
            MiSettingRow(
                icon = NexioIcons.MenuBook,
                iconColor = NexioPalette.Indigo,
                title = "功能导览",
                subtitle = "图文说明主要功能；有新功能时会自动补上"
            ) { onOpenTutorial() }
        }

        SettingId.ABOUT_APP -> {
            MiSettingRow(
                icon = NexioIcons.Info,
                iconColor = NexioPalette.Teal,
                title = "关于软件",
                subtitle = "版本 ${BuildConfig.VERSION_NAME} · 检查更新 / 开源信息"
            ) { onOpenAbout() }
        }
    }
}

@Composable
private fun MiGroup(visible: Boolean, index: Int = 0, content: @Composable () -> Unit) {
    if (!visible) return
    // 分组依次出现：对齐 miuix `TopAppBar` 小标题入场（1.0 / 0.3s 弹簧 + 20dp 位移 + 透明度），
    // 错峰间隔沿用 miuix 级联弹层 50ms 节拍；开启「减弱动态」时直接落到终态。
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(index) {
        if (!reduceMotion) {
            delay(50L * index)
            shown = true
        }
    }
    val t by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixNavMotion.titleShow(),
        label = "miuix-group-in"
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .graphicsLayer {
                alpha = t.coerceIn(0f, 1f)
                translationY = (1f - t.coerceIn(0f, 1f)) * MiuixNavMotion.TitleOffsetDp.dp.toPx()
            },
        cornerRadius = 20.dp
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
    // 统一走 NexioUI 偏好设置行：与关于页共用同一套按压反馈、连续圆角与图标底色
    NexioSettingRow(
        icon = icon,
        iconColor = iconColor,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = trailing
    )
}

/**
 * 恢复备份前的二次确认：明确列出备份内容、覆盖范围与不可撤销，确认前不会写入任何数据 */
@Composable
private fun RestoreBackupConfirmDialog(
    backup: BackupPayload,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    // 取消 / 返回：按 miuix exit 收拢后再回调；确认恢复保持原有 busy 流程不动
    val exit = rememberDialogExitTransition(reduceMotion)
    NexioOverlayDialog(onDismissRequest = { if (!busy) exit.dismissThen(onDismiss) }) {
        Box(
            modifier = Modifier.graphicsLayer {
                val t = exit.progress.value.coerceIn(0f, 1f)
                alpha = t
                val s = 0.94f + 0.06f * t
                scaleX = s
                scaleY = s
            }
        ) {
        NexioDialogCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
            Text(
                text = "恢复本地备份",
                style = MaterialTheme.typography.titleMedium,
                color = colors.miTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = buildString {
                    append("备份时间：${BackupManager.formatTime(backup.exportedAt)}")
                    if (backup.appVersion.isNotBlank()) append("（由 ${backup.appVersion} 导出）")
                    append("\n备份包含 ${backup.todos.size} 条待办、${backup.notes.size} 条笔记。\n\n")
                    append("恢复后会立即用备份内容替换当前全部待办和笔记，现有数据不会保留，且此操作不可撤销。")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.miTextSecondary
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(NexioCornerShape(12.dp))
                        .background(colors.miCardAlt)
                        .clickable(enabled = !busy) { if (!exit.closing) exit.dismissThen(onDismiss) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("取消", style = MaterialTheme.typography.labelLarge, color = colors.miTextSecondary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(NexioCornerShape(12.dp))
                        .background(if (busy) colors.danger.copy(alpha = 0.55f) else colors.danger)
                        .clickable(enabled = !busy) { if (!exit.closing) onConfirm() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (busy) "正在恢复…" else "确认恢复",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        }
    }
}
