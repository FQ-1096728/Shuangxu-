package com.shuangxu.todo.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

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

    // 入场：先以 0 组合，再拉到 1，否则 animateFloatAsState 初值就是目标值，看不到动画
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    // 返回键等同于右上角关闭：只收本次，不动「今日不再提示」的记录
    BackHandler { onClose() }

    val enter by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (reduceMotion) spring(stiffness = 10000f) else spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "promptEnter"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f * enter))
            .clickable(interactionSource = noRipple, indication = null) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .graphicsLayer {
                    val s = 0.94f + 0.06f * enter
                    scaleX = s
                    scaleY = s
                    alpha = enter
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "发现新版本",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.miCardAlt)
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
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
                                    Icons.Rounded.FiberManualRecord,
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
                                    color = colors.miTextPrimary,
                                    lineHeight = 21.sp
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
                        color = colors.danger,
                        lineHeight = 17.sp
                    )
                }

                Spacer(Modifier.height(18.dp))

                // 主按钮：下载 / 进度 / 重试
                val primaryLabel = when {
                    downloading -> "${(progress * 100).toInt()}%  正在下载"
                    installBlocked -> "去允许安装后重试"
                    else -> "下载并安装"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accent)
                        .clickable {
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
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (downloading) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "点这里取消",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.miTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCancelDownload() }
                            .padding(vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "今日不再提示",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.miTextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSuppressToday() }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                    Text(
                        "忽略此版本",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.miTextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onIgnore() }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
