package com.shuangxu.todo.ui.screens

import android.content.Intent
import android.net.Uri
import com.shuangxu.todo.ui.nexioui.NexioBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.components.SoftGlassPageHeader
import com.shuangxu.todo.ui.components.SoftGlassTopChrome
import com.shuangxu.todo.ui.components.rememberGlassHeaderInset
import com.shuangxu.todo.ui.glass.glassBackdropSource
import com.shuangxu.todo.ui.glass.rememberGlassBackdrop
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.update.SourceGroup
import com.shuangxu.todo.update.UpdateSource
import com.shuangxu.todo.viewmodel.UpdateUiState
import com.shuangxu.todo.viewmodel.UpdateViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.NexioPalette
import com.shuangxu.todo.ui.nexioui.NexioSettingRow

/**
 * 「关于软件」独立页面（设置 → 关于软件 进入）。
 *
 * 更新相关的一切都收在这里：自动检查开关、下载换源、手动检查、版本说明与下载安装。
 * 从设置页拆出来是因为它已经不是「一行版本号」的信息展示，而是一整套流程，
 * 塞在设置列表里会让每次进设置都要滚到最底部才能看到有没有更新。
 */
@Composable
fun AboutScreen(
    vm: UpdateViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val nav = rememberSystemNav()
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var sourceExpanded by rememberSaveable { mutableStateOf(false) }

    NexioBackHandler { onBack() }

    // 从系统「安装未知应用」授权页返回时自动续上安装，不用再点一次
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.reinstallIfReady()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val backdrop = rememberGlassBackdrop()
    val headerInset = rememberGlassHeaderInset()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.miBackground)
    ) {
        // 内容层录进采样源：滚动时从玻璃顶栏下方穿过并被渐进模糊
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassBackdropSource(backdrop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = headerInset, bottom = 24.dp + nav.bottomSpace)
            ) {
                BrandCard(version = vm.currentVersion, build = vm.currentVersionCode)

        SectionHeading("软件更新")

        MiCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                AboutRow(
                    icon = NexioIcons.Refresh,
                    iconColor = NexioPalette.Green,
                    title = "自动检查更新",
                    subtitle = if (state.autoCheck) "每次启动时静默检查，不下载" else "已关闭，仅手动检查"
                ) { vm.setAutoCheck(!state.autoCheck) }
                AboutRow(
                    icon = NexioIcons.SwapHoriz,
                    iconColor = NexioPalette.Blue,
                    title = "下载源",
                    subtitle = "${state.sourceName} · ${state.sourceNote}",
                    expandable = true,
                    expanded = sourceExpanded
                ) { sourceExpanded = !sourceExpanded }

                AnimatedVisibility(
                    visible = sourceExpanded,
                    enter = miuixMorphEnter(reduceMotion),
                    exit = miuixMorphExit(reduceMotion)
                ) {
                    SourcePicker(
                        selected = state.selectedSource,
                        onSelect = { source ->
                            sourceExpanded = false
                            vm.selectSource(source)
                        }
                    )
                }

                AboutRow(
                    icon = NexioIcons.SystemUpdate,
                    iconColor = NexioPalette.Violet,
                    title = if (state.checking) "正在检查…" else "立即检查更新",
                    subtitle = checkSubtitle(state)
                ) { vm.check(manual = true) }
            }
        }

        // 全部线路都失败时，把每条线路的具体原因列出来，否则「检查失败」没法排查
        if (!state.errorDetail.isNullOrBlank()) {
            Text(
                text = state.errorDetail.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
                modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp)
            )
        }

        // 404 说明「清单地址上根本没有文件」，换源解决不了，直接给出该点开的地址
        if (state.manifestMissing) {
            val probe = "https://raw.githubusercontent.com/${vm.repo}/main/version.json"
            val probeInteraction = remember { MutableInteractionSource() }
            val probeScale = rememberNexioPressScale(probeInteraction, pressedScale = 0.985f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .graphicsLayer {
                        scaleX = probeScale
                        scaleY = probeScale
                    }
                    .clip(NexioCornerShape(14.dp))
                    .background(colors.warning.copy(alpha = 0.12f))
                    .clickable(
                        interactionSource = probeInteraction,
                        indication = LocalIndication.current
                    ) { openUrl(context, probe) }
                    .padding(14.dp)
            ) {
                Text(
                    "清单文件不存在，不是网络问题",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.miTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "仓库可能是私有的，或 version.json 还没推送到 main 分支。点此在浏览器里打开清单地址确认：\n$probe",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary
                )
            }
        }

        UpdatePanel(
            state = state,
            currentVersion = vm.currentVersion,
            onDownload = vm::download,
            onCancel = vm::cancelDownload,
            onInstallAgain = vm::installAgain
        )

        SectionHeading("开源信息")

        MiCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                AboutRow(
                    icon = NexioIcons.Code,
                    iconColor = NexioPalette.Ink,
                    title = "源码仓库",
                    subtitle = "github.com/${vm.repo}"
                ) { openUrl(context, "https://github.com/${vm.repo}") }
                AboutRow(
                    icon = NexioIcons.Verified,
                    iconColor = NexioPalette.Teal,
                    title = "开源许可",
                    subtitle = "MIT License · 可自由修改与分发"
                ) { openUrl(context, "https://github.com/${vm.repo}/blob/main/LICENSE") }
                AboutRow(
                    icon = NexioIcons.BugReport,
                    iconColor = NexioPalette.Amber,
                    title = "问题反馈",
                    subtitle = "提交 Issue 或附上运行日志"
                ) { openUrl(context, "https://github.com/${vm.repo}/issues") }
            }
        }

        Text(
            "版本 ${vm.currentVersion}（${vm.currentVersionCode}）· 更新清单 version.json",
            style = MaterialTheme.typography.bodySmall,
            color = colors.miTextSecondary,
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp)
        )
            }
        }

        // 与主页 / 设置页同一套渐进模糊玻璃顶栏
        SoftGlassTopChrome(
            backdrop = backdrop,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            SoftGlassPageHeader(title = "关于软件", onBack = onBack)
        }
    }
}

@Composable
private fun BrandCard(version: String, build: Int) {
    val colors = LocalShuangxuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(NexioCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(colors.accent.copy(alpha = 0.18f), colors.accent.copy(alpha = 0.06f))
                )
            )
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(NexioCornerShape(18.dp))
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Text("霜", fontSize = NexioTheme.textStyles.hero.fontSize, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    "霜序",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.miTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "$version · build $build",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.miTextSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "待办、长期任务、打卡与笔记",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary
                )
            }
        }
    }
}

@Composable
private fun UpdatePanel(
    state: UpdateUiState,
    currentVersion: String,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstallAgain: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val info = state.info

    when {
        state.checking -> Unit

        info != null && info.hasUpdate -> MiCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        NexioIcons.CloudDownload,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "发现新版本 ${info.versionName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.miTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (info.forced) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "建议立即更新",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.danger
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    buildString {
                        append("当前 $currentVersion")
                        if (info.sizeBytes > 0) append(" · ${formatSize(info.sizeBytes)}")
                        if (info.publishedAt.isNotBlank()) append(" · ${info.publishedAt}")
                        if (state.sourceLabel.isNotBlank()) append(" · 来自 ${state.sourceLabel}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.miTextSecondary
                )

                if (info.notes.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        info.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.miTextPrimary
                    )
                }

                if (state.downloading) {
                    Spacer(Modifier.height(14.dp))
                    DownloadProgress(state.progress)
                }

                if (state.error != null && state.downloaded == null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger
                    )
                }

                if (state.installBlocked) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "需要允许「安装未知应用」。已跳转到系统授权页，允许后返回会自动继续安装。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning
                    )
                }

                Spacer(Modifier.height(16.dp))
                ActionButton(
                    text = when {
                        state.downloading -> "取消下载"
                        state.downloaded != null -> "安装已下载的版本"
                        else -> "下载并安装"
                    },
                    icon = if (state.downloading) NexioIcons.Download else NexioIcons.Update,
                    filled = !state.downloading,
                    onClick = {
                        when {
                            state.downloading -> onCancel()
                            state.downloaded != null -> onInstallAgain()
                            else -> onDownload()
                        }
                    }
                )
            }
        }

        state.checked && info != null && !info.hasUpdate -> MiCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    NexioIcons.CheckCircle,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "已是最新版本",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.miTextPrimary
                )
            }
        }
    }
}

@Composable
private fun DownloadProgress(progress: Float) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val animated by animateFloatAsState(
        targetValue = progress,
        // miuix `Slider` 落位弹簧（0.96 / 322）
        animationSpec = if (reduceMotion) snap() else MiuixMotion.sliderSettling(),
        label = "miuix-update-progress"
    )
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(NexioCornerShape(3.dp))
                .background(colors.accentSoft)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(NexioCornerShape(3.dp))
                    .background(colors.accent)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${(animated * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = colors.miTextSecondary
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: ImageVector,
    filled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.96f)
    val bg by animateNexioColor(if (filled) colors.accent else colors.accentSoft)
    val fg by animateNexioColor(if (filled) Color.White else colors.accent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(NexioCornerShape(14.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    val colors = LocalShuangxuColors.current
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = colors.miTextSecondary,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 2.dp)
    )
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String? = null,
    expandable: Boolean = false,
    expanded: Boolean = false,
    onClick: () -> Unit
) {
    // 与设置页共用同一套 NexioUI 偏好行：左图标浅染、标题 + 摘要、可按压下沉 / 展开旋转箭头
    NexioSettingRow(
        icon = icon,
        iconColor = iconColor,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        expandable = expandable,
        expanded = expanded
    )
}

/**
 * 下载源的展开面板。
 *
 * 十几个源用「点一下换一个」的方式轮转太难用：看不到有哪些、也不知道当前是第几个。
 * 摊开成列表，按国内加速 / CDN / 直连分组，选中的打勾，一眼能看清还有哪些备选。
 */
@Composable
private fun SourcePicker(
    selected: UpdateSource?,
    onSelect: (UpdateSource?) -> Unit
) {
    val colors = LocalShuangxuColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(NexioCornerShape(14.dp))
            .background(colors.miCardAlt)
            .padding(vertical = 4.dp)
    ) {
        SourceOption(
            label = "自动选择",
            note = "并行尝试全部线路，取最快的一条",
            selected = selected == null,
            accentLabel = true
        ) { onSelect(null) }

        SourceGroup.entries.forEach { group ->
            val items = UpdateSource.entries.filter { it.group == group }
            if (items.isEmpty()) return@forEach
            Text(
                text = group.label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.miTextSecondary,
                modifier = Modifier.padding(start = 50.dp, top = 10.dp, bottom = 2.dp)
            )
            items.forEach { source ->
                SourceOption(
                    label = source.label,
                    note = source.note,
                    selected = selected == source
                ) { onSelect(source) }
            }
        }
    }
}

@Composable
private fun SourceOption(
    label: String,
    note: String,
    selected: Boolean,
    accentLabel: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.985f)
    val markScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.86f,
        animationSpec = if (reduceMotion) snap() else MiuixMotion.scaleIn(),
        label = "miuix-source-mark"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() }
            .padding(start = 16.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = markScale
                    scaleY = markScale
                }
                .clip(NexioCapsuleShape)
                .then(
                    if (selected) Modifier.background(colors.accent)
                    else Modifier.border(1.5.dp, colors.textTertiary, NexioCapsuleShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    NexioIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) colors.accent else colors.miTextPrimary,
                fontWeight = if (selected || accentLabel) FontWeight.SemiBold else FontWeight.Normal
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.miTextSecondary
            )
        }
    }
}

private fun checkSubtitle(state: UpdateUiState): String = when {
    state.checking -> "正在请求版本清单…"
    state.error != null && !state.hasUpdate -> "检查失败：${state.error}"
    state.hasUpdate -> "上次检查 ${formatTime(state.lastCheckAt)}"
    state.checked -> "上次检查 ${formatTime(state.lastCheckAt)}"
    else -> "尚未检查"
}

private fun formatTime(ms: Long): String =
    if (ms <= 0L) "—"
    else SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ms))

private fun formatSize(bytes: Long): String = when {
    bytes <= 0L -> ""
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024f)
    else -> "%.1f MB".format(bytes / 1024f / 1024f)
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
