package com.shuangxu.todo.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.update.SourceGroup
import com.shuangxu.todo.update.UpdateSource
import com.shuangxu.todo.viewmodel.UpdateUiState
import com.shuangxu.todo.viewmodel.UpdateViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val nav = rememberSystemNav()
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var sourceExpanded by rememberSaveable { mutableStateOf(false) }

    BackHandler { onBack() }

    // 从系统「安装未知应用」授权页返回时自动续上安装，不用再点一次
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.reinstallIfReady()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.miBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp + nav.bottomSpace)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = colors.miTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                "关于软件",
                style = MaterialTheme.typography.displaySmall,
                color = colors.miTextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        BrandCard(version = vm.currentVersion, build = vm.currentVersionCode)

        SectionHeading("软件更新")

        MiCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                AboutRow(
                    icon = Icons.Rounded.Refresh,
                    iconColor = Color(0xFF34C759),
                    title = "自动检查更新",
                    subtitle = if (state.autoCheck) "每次启动时静默检查，不下载" else "已关闭，仅手动检查"
                ) { vm.setAutoCheck(!state.autoCheck) }
                AboutRow(
                    icon = Icons.Rounded.SwapHoriz,
                    iconColor = Color(0xFF0A84FF),
                    title = "下载源",
                    subtitle = "${state.sourceName} · ${state.sourceNote}",
                    expandable = true,
                    expanded = sourceExpanded
                ) { sourceExpanded = !sourceExpanded }

                AnimatedVisibility(
                    visible = sourceExpanded,
                    enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(160)),
                    exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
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
                    icon = Icons.Rounded.SystemUpdate,
                    iconColor = Color(0xFF7B61FF),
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
                lineHeight = 17.sp,
                modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp)
            )
        }

        // 404 说明「清单地址上根本没有文件」，换源解决不了，直接给出该点开的地址
        if (state.manifestMissing) {
            val probe = "https://raw.githubusercontent.com/${vm.repo}/main/version.json"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.warning.copy(alpha = 0.12f))
                    .clickable { openUrl(context, probe) }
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
                    color = colors.miTextSecondary,
                    lineHeight = 18.sp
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
                    icon = Icons.Rounded.Code,
                    iconColor = Color(0xFF1C1C1E),
                    title = "源码仓库",
                    subtitle = "github.com/${vm.repo}"
                ) { openUrl(context, "https://github.com/${vm.repo}") }
                AboutRow(
                    icon = Icons.Rounded.Verified,
                    iconColor = Color(0xFF5AC8FA),
                    title = "开源许可",
                    subtitle = "MIT License · 可自由修改与分发"
                ) { openUrl(context, "https://github.com/${vm.repo}/blob/main/LICENSE") }
                AboutRow(
                    icon = Icons.Rounded.BugReport,
                    iconColor = Color(0xFFFF9500),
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

@Composable
private fun BrandCard(version: String, build: Int) {
    val colors = LocalShuangxuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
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
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Text("霜", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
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
                        Icons.Rounded.CloudDownload,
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
                        color = colors.miTextPrimary,
                        lineHeight = 20.sp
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
                        color = colors.warning,
                        lineHeight = 18.sp
                    )
                }

                Spacer(Modifier.height(16.dp))
                ActionButton(
                    text = when {
                        state.downloading -> "取消下载"
                        state.downloaded != null -> "安装已下载的版本"
                        else -> "下载并安装"
                    },
                    icon = if (state.downloading) Icons.Rounded.Download else Icons.Rounded.Update,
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
                    Icons.Rounded.CheckCircle,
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
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "update-progress"
    )
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.accentSoft)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) colors.accent else colors.accentSoft)
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (filled) Color.White else colors.accent,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = if (filled) Color.White else colors.accent,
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
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    // 可展开行的箭头随展开状态转 180°，比换成另一个图标更连贯
    val arrow by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "about-arrow"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.miTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.miTextSecondary
                )
            }
        }
        if (expandable) {
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = colors.miTextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = arrow }
            )
        } else {
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = colors.miTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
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
            .clip(RoundedCornerShape(14.dp))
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
    val markScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.86f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = 0.62f,
            stiffness = 460f
        ),
        label = "source-mark"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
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
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(colors.accent)
                    else Modifier.border(1.5.dp, colors.textTertiary, CircleShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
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
