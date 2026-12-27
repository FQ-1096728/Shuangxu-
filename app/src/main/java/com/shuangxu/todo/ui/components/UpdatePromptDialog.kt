package com.shuangxu.todo.ui.components

import com.shuangxu.todo.ui.nexioui.NexioBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixDialogMotion
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import kotlinx.coroutines.launch

/**
 * 更新提醒弹窗。
 *
 * 视觉上分两层：背景压暗（模糊由调用方加在页面本身，见 HomeScreen 的 `blurWhen`），
 * 卡片保持清晰并带一层高光边，形成「模糊背景 + 高亮内容」的层次。
 *
 * 三个退出方式各有不同语义，别混：
 * - 右上角 ×：只关这一次，横幅还在，下次启动/手动检查还能看到；
 * - 今日不再提示：写当天日期，今天内不再自动弹；
 * - 忽略此版本：彻底安静，直到出现更高的 versionCode。
 */
@Composable
fun UpdatePromptDialog(
    versionName: String,
    publishedAt: String,
    lines: List<String>,
    downloading: Boolean,
    progress: Float,
    error: String?,
    installBlocked: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallAgain: () -> Unit,
    onClose: () -> Unit,
    onSuppressToday: () -> Unit,
    onIgnore: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val noRipple = remember { MutableInteractionSource() }

    // miuix DialogMotion.Default：居中面板从 centeredDialogStartScale 弹簧放大淡入，
    // 遮罩 300ms 减速淡入；退场 200ms 面板 + 350ms 遮罩，结束后再通知外部卸载。
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val longerSidePx = with(density) {
        maxOf(configuration.screenWidthDp, configuration.screenHeightDp).dp.toPx()
    }
    val startScale = MiuixDialogMotion.centeredStartScale(longerSidePx)
    val enter = remember { Animatable(0f) }
    val dim = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            enter.snapTo(1f)
            dim.snapTo(1f)
        } else {
            launch { enter.animateTo(1f, MiuixDialogMotion.enter()) }
            launch { dim.animateTo(1f, MiuixDialogMotion.dimEnter) }
        }
    }

    fun closeThen(action: () -> Unit) {
        if (closing) return
        closing = true
        if (reduceMotion) {
            action()
            return
        }
        scope.launch {
            launch { dim.animateTo(0f, MiuixDialogMotion.dimExit) }
            enter.animateTo(0f, MiuixDialogMotion.exit)
            action()
        }
    }

    // 返回键等同于右上角关闭：只收本次，不动「今日不再提示」的记录
    NexioBackHandler { closeThen(onClose) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f * dim.value))
            .clickable(interactionSource = noRipple, indication = null) { closeThen(onClose) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .graphicsLayer {
                    val t = enter.value.coerceIn(0f, 1f)
                    val s = startScale + (1f - startScale) * t
                    scaleX = s
                    scaleY = s
                    alpha = t
                }
                .clip(com.shuangxu.todo.ui.nexioui.NexioCornerShape(26.dp))
                .background(colors.miCard)
                // 拦截点击，避免点卡片内部被外层的「关闭」吃掉
                .clickable(interactionSource = noRipple, indication = null) { }
                .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 18.dp)
        ) {
            Column {
                // 标题行：标签 + 关闭
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(NexioCornerShape(8.dp))
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "发现新版本",
                            fontSize = NexioTheme.textStyles.footnote2.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val closeInteraction = remember { MutableInteractionSource() }
                    val closeScale = rememberNexioPressScale(closeInteraction, 0.88f)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = closeScale
                                scaleY = closeScale
                            }
                            .size(30.dp)
                            .clip(NexioCapsuleShape)
                            .background(colors.miCardAlt)
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = LocalIndication.current
                            ) { closeThen(onClose) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            NexioIcons.Close,
                            contentDescription = "关闭",
                            tint = colors.miTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    versionName.ifBlank { "新版本" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.miTextPrimary
                )
                if (publishedAt.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "发布于 $publishedAt",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.miTextSecondary
                    )
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (lines.isEmpty()) {
                        Text(
                            "这一版主要是细节修复与稳定性改进。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.miTextPrimary
                        )
                    } else {
                        lines.forEach { line ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    NexioIcons.FiberManualRecord,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(5.dp)
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    line,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.miTextPrimary
                                )
                            }
                        }
                    }
                }

                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger
                    )
                }

                Spacer(Modifier.height(18.dp))

                // 主按钮：下载 / 进度 / 重试
                val primaryLabel = when {
                    downloading -> "${(progress * 100).toInt()}%  正在下载"
                    installBlocked -> "去允许安装后重试"
                    else -> "下载并安装"
                }
                val primaryInteraction = remember { MutableInteractionSource() }
                val primaryScale = rememberNexioPressScale(primaryInteraction, 0.96f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .graphicsLayer {
                            scaleX = primaryScale
                            scaleY = primaryScale
                        }
                        .clip(NexioCornerShape(16.dp))
                        .background(colors.accent)
                        .clickable(
                            interactionSource = primaryInteraction,
                            indication = LocalIndication.current
                        ) {
                            when {
                                downloading -> Unit
                                installBlocked -> onInstallAgain()
                                else -> onDownload()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (downloading) {
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            color = Color.White.copy(alpha = 0.35f),
                            trackColor = Color.Transparent
                        )
                    }
                    Text(
                        primaryLabel,
                        color = Color.White,
                        fontSize = NexioTheme.textStyles.field.fontSize,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (downloading) {
                    Spacer(Modifier.height(8.dp))
                    val cancelInteraction = remember { MutableInteractionSource() }
                    val cancelScale = rememberNexioPressScale(cancelInteraction, 0.96f)
                    Text(
                        "点这里取消",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.miTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = cancelScale
                                scaleY = cancelScale
                            }
                            .clip(NexioCornerShape(8.dp))
                            .clickable(
                                interactionSource = cancelInteraction,
                                indication = LocalIndication.current
                            ) { onCancelDownload() }
                            .padding(vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val suppressInteraction = remember { MutableInteractionSource() }
                    val suppressScale = rememberNexioPressScale(suppressInteraction, 0.95f)
                    Text(
                        "今日不再提示",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.miTextSecondary,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = suppressScale
                                scaleY = suppressScale
                            }
                            .clip(NexioCornerShape(8.dp))
                            .clickable(
                                interactionSource = suppressInteraction,
                                indication = LocalIndication.current
                            ) { closeThen(onSuppressToday) }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                    val ignoreInteraction = remember { MutableInteractionSource() }
                    val ignoreScale = rememberNexioPressScale(ignoreInteraction, 0.95f)
                    Text(
                        "忽略此版本",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.miTextSecondary,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = ignoreScale
                                scaleY = ignoreScale
                            }
                            .clip(NexioCornerShape(8.dp))
                            .clickable(
                                interactionSource = ignoreInteraction,
                                indication = LocalIndication.current
                            ) { closeThen(onIgnore) }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
