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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.ui.nexioui.NexioChip
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioIconButton
import com.shuangxu.todo.ui.nexioui.rememberNexioShape
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.util.formatDateFull
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar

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

    // 底部面板入场：由下往上滑入 + 淡入，减弱动态时缩短为纯淡入
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) tween(160) else spring(dampingRatio = 1f, stiffness = 380f),
        label = "day-sheet-enter"
    )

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

    Dialog(
        onDismissRequest = onDismiss,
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
                    .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * enter))
                    .clickable(interactionSource = null, indication = null) { onDismiss() }
            )

            Column(
                modifier = Modifier
                    // 平板上别把面板拉成一整行，收在 520dp 内居中更像一张卡片
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .graphicsLayer {
                        alpha = enter
                        translationY = (1f - enter) * 56.dp.toPx()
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
                        icon = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        onClick = onDismiss,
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
                        icon = Icons.Rounded.Check,
                        contentDescription = "确定",
                        onClick = { onConfirm(selected) },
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
                        Icon(
                            Icons.Rounded.ChevronLeft, contentDescription = "上个月", tint = colors.textSecondary,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { monthOffset-- }
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Rounded.ChevronRight, contentDescription = "下个月", tint = colors.textSecondary,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { monthOffset++ }
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                            Text(
                                it, color = colors.textTertiary, fontSize = 12.sp, textAlign = TextAlign.Center,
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
                                            .clip(CircleShape)
                                            .background(cellBg)
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(1.dp, colors.accent, CircleShape)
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
                                            fontSize = 14.sp,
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clickable { onConfirm(0L) },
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
private fun HeaderCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(24.dp))
    }
}
