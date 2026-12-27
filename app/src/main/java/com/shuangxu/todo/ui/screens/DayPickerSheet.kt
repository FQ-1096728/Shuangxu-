package com.shuangxu.todo.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.glass.rememberSheetTransition
import com.shuangxu.todo.ui.nexioui.NexioOverlayDialog
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.ui.nexioui.NexioChip
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioIconButton
import com.shuangxu.todo.ui.nexioui.rememberNexioShape
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.MiuixSheetMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.util.formatDateFull
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.theme.NexioTheme

/**
 * 只选「哪一天」的轻量日历弹层，给长期任务的起止日、打卡任务的开始日用。
 * 与 TimePickerSheet 的日期页共用同一套月历几何，但去掉了时间/提醒/重复，
 * 避免为了选一个日期被迫面对一堆无关选项。
 *
 * @param quickPicks 快捷选项：文案 to 相对 [quickBase] 的天数偏移
 */
@Composable
fun DayPickerSheet(
    title: String,
    initialDay: Long,
    allowClear: Boolean = true,
    quickBase: Long = System.currentTimeMillis(),
    quickPicks: List<Pair<String, Int>> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // 底部面板：进入沿 miuix SheetMotion 弹簧自底部滑入（0.9 / 0.38s）+ 300ms 遮罩淡入；
    // 返回时沿同一条弹簧滑回底部、遮罩 250ms 淡出，落位后才交给父层卸载（减弱动态直接落位）。
    val transition = rememberSheetTransition(reduceMotion)

    var selected by remember {
        mutableLongStateOf(if (initialDay > 0L) startOfDay(initialDay) else startOfDay(System.currentTimeMillis()))
    }
    var monthOffset by remember { mutableIntStateOf(0) }

    val base = remember(selected, monthOffset) {
        Calendar.getInstance().apply {
            timeInMillis = selected
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val year = base.get(Calendar.YEAR)
    val month = base.get(Calendar.MONTH)
    val daysInMonth = base.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leading = (base.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    val cells = buildList<Int?> {
        repeat(leading) { add(null) }
        repeat(daysInMonth) { add(it + 1) }
        while (size % 7 != 0) add(null)
    }

    NexioOverlayDialog(
        onDismissRequest = { transition.dismissThen(onDismiss) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * transition.dim.value))
                    }
                    .clickable(interactionSource = null, indication = null) { transition.dismissThen(onDismiss) }
            )

            Column(
                modifier = Modifier
                    // 平板上别把面板拉成一整行，收在 520dp 内居中更像一张卡片
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .graphicsLayer {
                        // miuix SheetMotion.Default：按整屏容器高度从底部滑入 / 滑回，面板本身不淡入
                        translationY = screenHeightPx * (1f - transition.enter.value)
                    }
                    .background(
                        colors.sheetBackground,
                        NexioCornerShape(
                            topStart = radius + 8.dp,
                            topEnd = radius + 8.dp,
                            bottomEnd = 0.dp,
                            bottomStart = 0.dp
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexioIconButton(
                        icon = NexioIcons.Close,
                        contentDescription = "关闭",
                        onClick = { transition.dismissThen(onDismiss) },
                        size = 38.dp,
                        iconSize = 20.dp,
                        containerColor = colors.miCardAlt,
                        contentColor = colors.textSecondary
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    NexioIconButton(
                        icon = NexioIcons.Check,
                        contentDescription = "确定",
                        onClick = {
                            val pick = selected
                            transition.dismissThen { onConfirm(pick) }
                        },
                        size = 38.dp,
                        iconSize = 20.dp,
                        containerColor = colors.accent,
                        contentColor = Color.White
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${year}年${month + 1}月",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        MonthArrow(NexioIcons.ChevronLeft, "上个月") { monthOffset-- }
                        Spacer(Modifier.width(8.dp))
                        MonthArrow(NexioIcons.ChevronRight, "下个月") { monthOffset++ }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                            Text(
                                it, color = colors.textTertiary, fontSize = NexioTheme.textStyles.caption.fontSize, textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))

                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                if (day == null) {
                                    Spacer(Modifier.weight(1f).height(44.dp))
                                } else {
                                    val dayMillis = Calendar.getInstance().apply {
                                        set(year, month, day, 0, 0, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                    val isSelected = dayMillis == selected
                                    val isToday = dayMillis == startOfDay(System.currentTimeMillis())
                                    val cellInteraction = remember { MutableInteractionSource() }
                                    val cellScale = rememberNexioPressScale(cellInteraction, 0.9f)
                                    val cellBg by animateNexioColor(if (isSelected) colors.accent else Color.Transparent, 180)
                                    val cellText by animateNexioColor(if (isSelected) Color.White else colors.textPrimary, 180)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .padding(2.dp)
                                            .graphicsLayer {
                                                scaleX = cellScale
                                                scaleY = cellScale
                                            }
                                            .clip(NexioCapsuleShape)
                                            .background(cellBg)
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(1.dp, colors.accent, NexioCapsuleShape)
                                                } else Modifier
                                            )
                                            .clickable(
                                                interactionSource = cellInteraction,
                                                indication = LocalIndication.current
                                            ) { selected = dayMillis },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            color = cellText,
                                            fontSize = NexioTheme.textStyles.body2.fontSize,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (quickPicks.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPicks.forEach { (label, offset) ->
                                val target = Calendar.getInstance().apply {
                                    timeInMillis = startOfDay(quickBase)
                                    add(Calendar.DAY_OF_MONTH, offset)
                                }.timeInMillis
                                NexioChip(
                                    text = label,
                                    selected = target == selected,
                                    onClick = { selected = target },
                                    modifier = Modifier.weight(1f),
                                    height = 40.dp,
                                    cornerRadius = 13.dp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = formatDateFull(selected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    if (allowClear) {
                        Spacer(Modifier.height(14.dp))
                        val clearInteraction = remember { MutableInteractionSource() }
                        val clearScale = rememberNexioPressScale(clearInteraction, 0.97f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .graphicsLayer {
                                    scaleX = clearScale
                                    scaleY = clearScale
                                }
                                .clip(NexioCornerShape(12.dp))
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = LocalIndication.current
                                ) { transition.dismissThen { onConfirm(0L) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("清除日期", color = colors.danger, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, 0.88f)
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(32.dp)
            .clip(NexioCapsuleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun HeaderCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, 0.88f)
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(40.dp)
            .clip(NexioCapsuleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(24.dp))
    }
}
