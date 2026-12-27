package com.shuangxu.todo.ui.screens

import com.shuangxu.todo.ui.nexioui.NexioBackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import com.shuangxu.todo.data.TutorialArt
import com.shuangxu.todo.data.TutorialStep
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import kotlinx.coroutines.launch
import com.shuangxu.todo.ui.nexioui.NexioButton
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioTopCornerShape
import com.shuangxu.todo.ui.nexioui.NexioBottomCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme

/**
 * 功能导览全屏层。
 *
 * 只在有新内容时出现：全新安装看到全部基础功能，老用户升级后只看到 `since` 大于
 * 上次学习版本的那几条。所以这里不做「欢迎页」式的仪式，直接进内容。
 */
@Composable
fun TutorialOverlay(
    steps: List<TutorialStep>,
    onFinish: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val pagerState = rememberPagerState(pageCount = { steps.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage >= steps.lastIndex
    val skipInteraction = remember { MutableInteractionSource() }
    val skipScale = rememberNexioPressScale(skipInteraction, pressedScale = 0.94f)

    NexioBackHandler { onFinish() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (steps.size > 1) "新功能导览" else "功能导览",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "跳过",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = skipScale
                            scaleY = skipScale
                        }
                        .clip(NexioCornerShape(8.dp))
                        .clickable(
                            interactionSource = skipInteraction,
                            indication = LocalIndication.current
                        ) { onFinish() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { index ->
                TutorialPage(step = steps[index])
            }

            // 页码圆点
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.indices.forEach { index ->
                    val active = index == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 18.dp else 6.dp,
                        animationSpec = if (reduceMotion) snap() else MiuixMotion.default(),
                        label = "miuix-tutorial-dot-width"
                    )
                    val dotColor by animateNexioColor(
                        targetValue = if (active) colors.accent else colors.textTertiary.copy(alpha = 0.35f)
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(NexioCapsuleShape)
                            .background(dotColor)
                    )
                }
            }

            NexioButton(
                text = if (isLast) "开始使用" else "下一步",
                onClick = {
                    if (isLast) onFinish()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                cornerRadius = 16.dp,
                height = 50.dp
            )
        }
    }
}

@Composable
private fun TutorialPage(step: TutorialStep) {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArtFrame(step.art)
        Spacer(Modifier.height(22.dp))
        Text(
            step.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            step.lead,
            style = NexioTheme.textStyles.field,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            step.bullets.forEach { bullet ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        NexioIcons.Check,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        bullet,
                        style = NexioTheme.textStyles.body2,
                        color = colors.textSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

// ---------------------------------------------------------------- 插图

@Composable
private fun ArtFrame(art: TutorialArt) {
    val colors = LocalShuangxuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp)
            .clip(NexioCornerShape(22.dp))
            .background(colors.miCardAlt),
        contentAlignment = Alignment.Center
    ) {
        when (art) {
            TutorialArt.Tasks -> ArtTasks()
            TutorialArt.Detail -> ArtDetail()
            TutorialArt.Notes -> ArtNotes()
            TutorialArt.Widget -> ArtWidget()
            TutorialArt.Update -> ArtUpdate()
            TutorialArt.Prompt -> ArtPrompt()
            TutorialArt.Growth -> ArtGrowth()
            TutorialArt.Sort -> ArtSort()
            TutorialArt.Alarm -> ArtAlarm()
        }
    }
}

@Composable
private fun BoxScope.ArtTasks() {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        repeat(3) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NexioCornerShape(12.dp))
                    .background(colors.miCard)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(NexioCapsuleShape)
                        .background(
                            when (index) {
                                0 -> colors.success
                                1 -> colors.priorityHigh.copy(alpha = 0.9f)
                                else -> colors.accent.copy(alpha = 0.20f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (index == 0) {
                        Icon(
                            NexioIcons.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Bar(fraction = if (index == 1) 0.66f else 0.52f, height = 8.dp, color = colors.textPrimary.copy(alpha = 0.55f))
                    Spacer(Modifier.height(5.dp))
                    Bar(fraction = 0.3f, height = 6.dp, color = colors.textTertiary.copy(alpha = 0.45f))
                }
                if (index == 1) {
                    Box(
                        modifier = Modifier
                            .clip(NexioCornerShape(6.dp))
                            .background(colors.warning.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("长期", fontSize = NexioTheme.textStyles.nano.fontSize, color = colors.warning, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ArtDetail() {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 34.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NexioTopCornerShape(12.dp))
                .background(colors.miCard)
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(NexioCapsuleShape)
                        .background(colors.accent.copy(alpha = 0.22f))
                )
                Spacer(Modifier.width(9.dp))
                Bar(fraction = 0.55f, height = 8.dp, color = colors.textPrimary.copy(alpha = 0.5f))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NexioBottomCornerShape(12.dp))
                .background(colors.miCard.copy(alpha = 0.72f))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Bar(fraction = 0.78f, height = 6.dp, color = colors.textTertiary.copy(alpha = 0.5f))
                Bar(fraction = 0.6f, height = 6.dp, color = colors.textTertiary.copy(alpha = 0.5f))
                Spacer(Modifier.height(2.dp))
                Row {
                    PillButton("修改", colors.accent)
                    Spacer(Modifier.width(8.dp))
                    PillButton("删除", colors.danger)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(22.dp)
                .clip(NexioCapsuleShape)
                .background(colors.accent),
            contentAlignment = Alignment.Center
        ) {
            Text("↓", fontSize = NexioTheme.textStyles.footnote2.fontSize, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BoxScope.ArtNotes() {
    val colors = LocalShuangxuColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph("序", colors.textTertiary)
            Text("  ⇄  ", fontSize = NexioTheme.textStyles.field.fontSize, color = colors.textTertiary)
            Glyph("记", colors.accent)
        }
        Box(
            modifier = Modifier
                .width(190.dp)
                .height(74.dp)
                .clip(NexioCornerShape(12.dp))
                .background(colors.miCard)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Bar(fraction = 0.5f, height = 8.dp, color = colors.textPrimary.copy(alpha = 0.5f))
                Bar(fraction = 0.85f, height = 6.dp, color = colors.textTertiary.copy(alpha = 0.45f))
                Bar(fraction = 0.7f, height = 6.dp, color = colors.textTertiary.copy(alpha = 0.45f))
            }
        }
    }
}

@Composable
private fun BoxScope.ArtWidget() {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        WidgetTile(48.dp, 48.dp, colors.accent.copy(alpha = 0.18f), colors)
        WidgetTile(48.dp, 86.dp, colors.miCard, colors)
        WidgetTile(48.dp, 120.dp, colors.miCard, colors)
    }
}

@Composable
private fun WidgetTile(width: Dp, height: Dp, color: Color, colors: com.shuangxu.todo.ui.theme.ShuangxuColors) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(NexioCornerShape(10.dp))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(NexioCapsuleShape)
                .background(colors.accent.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun BoxScope.ArtUpdate() {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(NexioCapsuleShape)
                .background(colors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text("↑", fontSize = NexioTheme.textStyles.title2.fontSize, color = colors.accent, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(NexioCornerShape(4.dp))
                .background(colors.textTertiary.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(8.dp)
                    .clip(NexioCornerShape(4.dp))
                    .background(colors.accent)
            )
        }
        Text("12 小时节流 · 不反复联网", fontSize = NexioTheme.textStyles.micro.fontSize, color = colors.textTertiary)
    }
}

@Composable
private fun BoxScope.ArtPrompt() {
    val colors = LocalShuangxuColors.current
    // 背景暗示：被虚化的页面
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(2) { Bar(fraction = if (it == 0) 0.9f else 0.7f, height = 7.dp, color = colors.textTertiary.copy(alpha = 0.25f)) }
        Spacer(Modifier.height(6.dp))
        // 弹窗本体
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NexioCornerShape(16.dp))
                .background(colors.miCard)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("发现新版本", fontSize = NexioTheme.textStyles.nano.fontSize, color = colors.accent, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Icon(NexioIcons.Close, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(10.dp))
                }
                Bar(fraction = 0.45f, height = 9.dp, color = colors.textPrimary.copy(alpha = 0.55f))
                Bar(fraction = 0.85f, height = 6.dp, color = colors.textTertiary.copy(alpha = 0.45f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(NexioCornerShape(8.dp))
                        .background(colors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text("下载并安装", fontSize = NexioTheme.textStyles.nano.fontSize, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ArtGrowth() {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GrowthRow("第一版：基础功能", 0.72f, colors, active = false)
        GrowthRow("第二版：又加了几条", 0.84f, colors, active = false)
        GrowthRow("这一版：只讲新增的", 0.96f, colors, active = true)
    }
}

@Composable
private fun GrowthRow(text: String, widthFraction: Float, colors: com.shuangxu.todo.ui.theme.ShuangxuColors, active: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(44.dp)
            .clip(NexioCornerShape(12.dp))
            .background(if (active) colors.miCard else colors.miCard.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                NexioIcons.AutoAwesome,
                contentDescription = null,
                tint = if (active) colors.accent else colors.textTertiary.copy(alpha = 0.45f),
                modifier = Modifier.size(if (active) 15.dp else 12.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text,
                fontSize = NexioTheme.textStyles.micro.fontSize,
                color = if (active) colors.textPrimary else colors.textTertiary.copy(alpha = 0.7f),
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun BoxScope.ArtSort() {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        SortDemoGroup("高优先级", 1, colors.priorityHigh, 0.68f)
        SortDemoGroup("中优先级", 2, colors.priorityMedium, 0.54f)
        SortDemoGroup("低优先级", 1, colors.priorityLow, 0.42f)
    }
}

/**
 * 分组示意图里的一段：细色条 +「高/中/低」+ 条数，下面跟几条卡片。
 * 只画结构不画文字，避免插图里出现一堆看不清的小字。
 */
@Composable
private fun SortDemoGroup(label: String, count: Int, accent: Color, barFraction: Float) {
    val colors = LocalShuangxuColors.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(
                Modifier
                    .width(3.dp)
                    .height(10.dp)
                    .clip(NexioCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = NexioTheme.textStyles.nano.fontSize, color = colors.textSecondary)
            Spacer(Modifier.width(5.dp))
            Text("$count", fontSize = NexioTheme.textStyles.tiny.fontSize, color = colors.textTertiary)
        }
        repeat(count) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NexioCornerShape(9.dp))
                    .background(colors.miCard)
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(NexioCapsuleShape)
                        .background(accent.copy(alpha = 0.22f))
                )
                Spacer(Modifier.width(8.dp))
                Bar(
                    fraction = if (index == 0) barFraction else barFraction * 0.72f,
                    height = 6.dp,
                    color = colors.textPrimary.copy(alpha = 0.3f)
                )
            }
        }
    }
}

/**
 * 系统闹钟联动示意图：一个「正在响」的钟面 + 联动控件。
 * 只表达「到点由系统闹钟唤醒并响铃通知」，细节留给正文。
 */
@Composable
private fun BoxScope.ArtAlarm() {
    val colors = LocalShuangxuColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(NexioCapsuleShape)
                .background(colors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("07:30", fontSize = NexioTheme.textStyles.main.fontSize, color = colors.accent, fontWeight = FontWeight.SemiBold)
                Text("该起了", fontSize = NexioTheme.textStyles.tiny.fontSize, color = colors.accent.copy(alpha = 0.85f))
            }
        }
        Box(
            modifier = Modifier
                .clip(NexioCornerShape(6.dp))
                .background(colors.accent)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text("系统闹钟联动", fontSize = NexioTheme.textStyles.nano.fontSize, color = Color.White, fontWeight = FontWeight.Medium)
        }
        Text("状态栏显示闹钟 · 到点响铃通知", fontSize = NexioTheme.textStyles.nano.fontSize, color = colors.textTertiary)
    }
}

@Composable
private fun Bar(fraction: Float, height: Dp, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
            .height(height)
            .clip(NexioCornerShape(height / 2))
            .background(color)
    )
}

@Composable
private fun PillButton(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(NexioCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, fontSize = NexioTheme.textStyles.nano.fontSize, color = color, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Glyph(text: String, color: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(NexioCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = NexioTheme.textStyles.title4.fontSize, color = color, fontWeight = FontWeight.SemiBold)
    }
}
