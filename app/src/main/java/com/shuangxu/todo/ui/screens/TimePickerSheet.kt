package com.shuangxu.todo.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.shuangxu.todo.ui.glass.rememberDialogExitTransition
import com.shuangxu.todo.ui.glass.rememberSheetTransition
import com.shuangxu.todo.ui.nexioui.NexioOverlayDialog
import com.shuangxu.todo.ui.nexioui.NexioTimeWheel
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.components.NexioSwitch
import com.shuangxu.todo.ui.nexioui.NexioButton
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioDialogCard
import com.shuangxu.todo.ui.nexioui.NexioIconButton
import com.shuangxu.todo.ui.nexioui.NexioSegment
import com.shuangxu.todo.ui.nexioui.NexioSegmentedControl
import com.shuangxu.todo.ui.nexioui.NexioTextButton
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.MiuixSheetMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatDateFull
import com.shuangxu.todo.util.formatDayLabel
import com.shuangxu.todo.util.formatDuration
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.theme.NexioTheme

/** 时间与提醒模块的最终选择结果 */
data class TimeSelection(
    val dueAt: Long = 0L,
    val startAt: Long = 0L,
    val endAt: Long = 0L,
    val allDay: Boolean = false,
    val reminderMinutes: Int = -1,
    val repeatRule: String = "none"
) {
    val primaryTime: Long get() = if (startAt > 0L) startAt else dueAt
    val hasTime: Boolean get() = primaryTime > 0L
}

private val REMINDER_OPTIONS = listOf(-1 to "不提醒", 0 to "准时", 5 to "5分钟前", 15 to "15分钟前", 30 to "30分钟前", 60 to "1小时前", 1440 to "1天前")
private val REPEAT_OPTIONS = listOf("none" to "不重复", "daily" to "每天", "weekly" to "每周", "monthly" to "每月", "workday" to "工作日")

private fun reminderLabel(minutes: Int): String = REMINDER_OPTIONS.firstOrNull { it.first == minutes }?.second ?: "准时"
private fun repeatLabel(rule: String): String = REPEAT_OPTIONS.firstOrNull { it.first == rule }?.second ?: "不重复"

/**
 * 时间与提醒底部弹层：日期 / 时间段 双标签页，含提醒与重复设置。
 * initialTab: 0=日期 1=时间段
 */
@Composable
fun TimePickerSheet(
    initial: TimeSelection,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (TimeSelection) -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    var tab by remember { mutableIntStateOf(initialTab) }

    // 底部面板：进入沿 miuix SheetMotion 弹簧自底部滑入（0.9 / 0.38s）+ 300ms 遮罩淡入；
    // 返回时沿同一条弹簧滑回底部、遮罩 250ms 淡出，落位后才交给父层卸载（减弱动态直接落位）。
    val transition = rememberSheetTransition(reduceMotion)

    var selectedDay by remember {
        mutableLongStateOf(
            if (initial.primaryTime > 0L) startOfDay(initial.primaryTime)
            else startOfDay(System.currentTimeMillis())
        )
    }
    var monthOffset by remember { mutableIntStateOf(0) }
    var singleTime by remember { mutableLongStateOf(initial.dueAt) }
    var rangeStart by remember {
        mutableLongStateOf(if (initial.startAt > 0L) initial.startAt else 0L)
    }
    var rangeEnd by remember {
        mutableLongStateOf(if (initial.endAt > 0L) initial.endAt else 0L)
    }
    var allDay by remember { mutableStateOf(initial.allDay) }
    var reminder by remember { mutableIntStateOf(initial.reminderMinutes) }
    var repeat by remember { mutableStateOf(initial.repeatRule) }

    // null=不显示；0=单点时间 1=开始 2=结束
    var timePickerTarget by remember { mutableStateOf<Int?>(null) }
    var showReminder by remember { mutableStateOf(false) }
    var showRepeat by remember { mutableStateOf(false) }

    fun buildResult(): TimeSelection = if (tab == 0) {
        TimeSelection(
            dueAt = singleTime,
            reminderMinutes = if (singleTime > 0L) reminder else -1,
            repeatRule = repeat
        )
    } else {
        val start = if (allDay) startOfDay(selectedDay) else rangeStart
        var end = if (allDay) startOfDay(selectedDay) + 86_399_999L else rangeEnd
        if (start > 0L && end <= start) end = start + 3_600_000L
        TimeSelection(
            startAt = start,
            endAt = end,
            allDay = allDay,
            reminderMinutes = if (start > 0L) reminder else -1,
            repeatRule = repeat
        )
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
                    // 平板上收窄居中：满宽的话时间轮盘会散得太开
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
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
                // 头部：关闭 / 标签 / 完成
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
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        NexioSegmentedControl(
                            options = listOf(NexioSegment("日期"), NexioSegment("时间段")),
                            selectedIndex = tab,
                            onSelect = { tab = it },
                            modifier = Modifier.width(188.dp),
                            height = 36.dp,
                            cornerRadius = 18.dp
                        )
                    }
                    NexioButton(
                        text = "完成",
                        onClick = {
                            val result = buildResult()
                            transition.dismissThen { onConfirm(result) }
                        },
                        height = 38.dp,
                        cornerRadius = 19.dp,
                        contentHorizontalPadding = 14.dp
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    if (tab == 0) {
                        DateTab(
                            selectedDay = selectedDay,
                            monthOffset = monthOffset,
                            onMonthChange = { monthOffset += it },
                            onSelectDay = { selectedDay = it },
                            singleTime = singleTime,
                            onPickTime = { timePickerTarget = 0 },
                            onClearTime = { singleTime = 0L },
                            reminder = reminder,
                            onReminderClick = { showReminder = true },
                            onClearReminder = { reminder = -1 },
                            repeat = repeat,
                            onRepeatClick = { showRepeat = true }
                        )
                    } else {
                        RangeTab(
                            selectedDay = selectedDay,
                            start = rangeStart,
                            end = rangeEnd,
                            allDay = allDay,
                            onAllDayChange = { allDay = it },
                            onPickStart = { timePickerTarget = 1 },
                            onPickEnd = { timePickerTarget = 2 },
                            reminder = reminder,
                            onReminderClick = { showReminder = true },
                            onClearReminder = { reminder = -1 },
                            repeat = repeat,
                            onRepeatClick = { showRepeat = true }
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    val clearInteraction = remember { MutableInteractionSource() }
                    val clearScale = rememberNexioPressScale(clearInteraction, 0.96f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                            .graphicsLayer {
                                scaleX = clearScale
                                scaleY = clearScale
                            }
                            .clip(NexioCornerShape(12.dp))
                            .clickable(
                                interactionSource = clearInteraction,
                                indication = LocalIndication.current
                            ) {
                                val cleared = TimeSelection(reminderMinutes = -1, repeatRule = "none")
                                transition.dismissThen { onConfirm(cleared) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("清除", color = colors.danger, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    timePickerTarget?.let { target ->
        val base = when (target) {
            0 -> if (singleTime > 0L) singleTime else with(Calendar.getInstance()) {
                set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); timeInMillis
            }
            1 -> if (rangeStart > 0L) rangeStart else with(selectedDay) {
                Calendar.getInstance().apply {
                    timeInMillis = this@with
                    set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0)
                }.timeInMillis
            }
            else -> if (rangeEnd > 0L) rangeEnd else with(Calendar.getInstance()) {
                set(Calendar.HOUR_OF_DAY, 21); set(Calendar.MINUTE, 0); timeInMillis
            }
        }
        ClockPickerDialog(
            initial = base,
            onDismiss = { timePickerTarget = null },
            onConfirm = { ms ->
                when (target) {
                    0 -> singleTime = combineWithSelectedDay(ms, selectedDay)
                    1 -> {
                        rangeStart = combineWithSelectedDay(ms, selectedDay)
                        if (rangeEnd <= rangeStart) rangeEnd = rangeStart + 3_600_000L
                    }
                    else -> {
                        rangeEnd = combineWithSelectedDay(ms, selectedDay)
                        if (rangeStart <= 0L) rangeStart = selectedDay
                        if (rangeEnd <= rangeStart) rangeEnd = rangeStart + 3_600_000L
                    }
                }
                timePickerTarget = null
            }
        )
    }

    if (showReminder) {
        OptionDialog(
            title = "提醒",
            options = REMINDER_OPTIONS.map { it.second to it.first },
            current = reminder,
            onDismiss = { showReminder = false },
            onSelect = { reminder = it; showReminder = false }
        )
    }
    if (showRepeat) {
        OptionDialog(
            title = "重复",
            options = REPEAT_OPTIONS.map { it.second to it.first },
            current = repeat,
            onDismiss = { showRepeat = false },
            onSelect = { repeat = it; showRepeat = false }
        )
    }
}

private fun combineWithSelectedDay(time: Long, day: Long): Long {
    val source = Calendar.getInstance().apply { timeInMillis = time }
    return Calendar.getInstance().apply {
        timeInMillis = day
        set(Calendar.HOUR_OF_DAY, source.get(Calendar.HOUR_OF_DAY))
        set(Calendar.MINUTE, source.get(Calendar.MINUTE))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@Composable
private fun HeaderIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, 0.88f)
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(38.dp)
            .clip(NexioCapsuleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = colors.accent, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun TabLabel(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, 0.96f)
    val labelColor by animateNexioColor(if (selected) colors.accent else colors.textTertiary)
    val indicatorColor by animateNexioColor(if (selected) colors.accent else Color.Transparent)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(NexioCornerShape(8.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = labelColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .height(2.dp)
                .width(26.dp)
                .clip(NexioCornerShape(2.dp))
                .background(indicatorColor)
        )
    }
}

@Composable
private fun MonthChevron(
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
private fun DateTab(
    selectedDay: Long,
    monthOffset: Int,
    onMonthChange: (Int) -> Unit,
    onSelectDay: (Long) -> Unit,
    singleTime: Long,
    onPickTime: () -> Unit,
    onClearTime: () -> Unit,
    reminder: Int,
    onReminderClick: () -> Unit,
    onClearReminder: () -> Unit,
    repeat: String,
    onRepeatClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    val base = Calendar.getInstance().apply {
        timeInMillis = selectedDay
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
    }
    val year = base.get(Calendar.YEAR)
    val month = base.get(Calendar.MONTH)
    val days = base.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDay = Calendar.getInstance().apply {
        set(year, month, 1)
    }.get(Calendar.DAY_OF_WEEK)
    val leading = (firstDay - Calendar.MONDAY + 7) % 7
    val cells = buildList<Int?> {
        repeat(leading) { add(null) }
        repeat(days) { add(it + 1) }
        while (size % 7 != 0) add(null)
    }

    Spacer(Modifier.height(6.dp))
    Text("${month + 1}月", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
    Spacer(Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        MonthChevron(NexioIcons.ChevronLeft, "上个月") { onMonthChange(-1) }
        Spacer(Modifier.width(12.dp))
        MonthChevron(NexioIcons.ChevronRight, "下个月") { onMonthChange(1) }
    }
    Spacer(Modifier.height(4.dp))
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
                    val isSelected = dayMillis == selectedDay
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
                            .clickable(
                                interactionSource = cellInteraction,
                                indication = LocalIndication.current
                            ) { onSelectDay(dayMillis) },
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

    Spacer(Modifier.height(16.dp))
    MiCard(modifier = Modifier.fillMaxWidth(), radius = radius + 2.dp, color = colors.miCard) {
        Column(Modifier.padding(vertical = 6.dp, horizontal = 16.dp)) {
            DetailRow(
                icon = NexioIcons.Schedule,
                label = "时间",
                value = formatChineseTime(singleTime),
                showClear = singleTime > 0L,
                onClick = onPickTime,
                onClear = onClearTime
            )
            Spacer(Modifier.height(4.dp))
            DetailRow(
                icon = NexioIcons.Alarm,
                label = "提醒",
                value = reminderLabel(reminder),
                showClear = reminder >= 0,
                onClick = onReminderClick,
                onClear = onClearReminder
            )
            Spacer(Modifier.height(4.dp))
            DetailRow(
                icon = NexioIcons.Repeat,
                label = "重复",
                value = repeatLabel(repeat),
                showClear = false,
                onClick = onRepeatClick,
                onClear = {}
            )
        }
    }
}

@Composable
private fun RangeTab(
    selectedDay: Long,
    start: Long,
    end: Long,
    allDay: Boolean,
    onAllDayChange: (Boolean) -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    reminder: Int,
    onReminderClick: () -> Unit,
    onClearReminder: () -> Unit,
    repeat: String,
    onRepeatClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current

    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
        MiCard(
            modifier = Modifier
                .weight(1f)
                .height(104.dp),
            radius = radius,
            color = colors.miCard
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("日期", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                Text(
                    formatDateFull(selectedDay), color = colors.accent,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(formatDayLabel(selectedDay), style = MaterialTheme.typography.labelMedium, color = colors.textTertiary)
            }
        }
        Spacer(Modifier.width(10.dp))
        MiCard(
            modifier = Modifier
                .weight(1f)
                .height(104.dp),
            radius = radius,
            color = colors.miCard
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("时间", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (allDay) "全天" else "${formatChineseTime(start)} - ${formatChineseTime(end)}",
                    color = colors.accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (allDay) "全天时段" else formatDuration(start, end),
                    style = MaterialTheme.typography.labelMedium, color = colors.textTertiary
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    MiCard(modifier = Modifier.fillMaxWidth(), radius = radius, color = colors.miCard) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("全天", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
            NexioSwitch(checked = allDay, onCheckedChange = onAllDayChange)
        }
    }
    if (!allDay) {
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            com.shuangxu.todo.ui.nexioui.NexioChip(
                text = "开始 ${formatChineseTime(start)}",
                selected = false,
                onClick = onPickStart,
                modifier = Modifier.weight(1f),
                height = 52.dp,
                cornerRadius = 16.dp,
                unselectedContainerColor = colors.accentSoft,
                unselectedContentColor = colors.accent
            )
            Spacer(Modifier.width(10.dp))
            com.shuangxu.todo.ui.nexioui.NexioChip(
                text = "结束 ${formatChineseTime(end)}",
                selected = false,
                onClick = onPickEnd,
                modifier = Modifier.weight(1f),
                height = 52.dp,
                cornerRadius = 16.dp,
                unselectedContainerColor = colors.accentSoft,
                unselectedContentColor = colors.accent
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    MiCard(modifier = Modifier.fillMaxWidth(), radius = radius, color = colors.miCard) {
        Column(Modifier.padding(vertical = 6.dp, horizontal = 16.dp)) {
            DetailRow(
                icon = NexioIcons.Alarm,
                label = "提醒",
                value = reminderLabel(reminder),
                showClear = reminder >= 0,
                onClick = onReminderClick,
                onClear = onClearReminder
            )
            Spacer(Modifier.height(4.dp))
            DetailRow(
                icon = NexioIcons.Repeat,
                label = "重复",
                value = repeatLabel(repeat),
                showClear = false,
                onClick = onRepeatClick,
                onClear = {}
            )
        }
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    showClear: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, 0.985f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.accent)
        }
        if (showClear) {
            Spacer(Modifier.width(4.dp))
            val clearInteraction = remember { MutableInteractionSource() }
            val clearScale = rememberNexioPressScale(clearInteraction, 0.85f)
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = clearScale
                        scaleY = clearScale
                    }
                    .size(24.dp)
                    .clip(NexioCapsuleShape)
                    .clickable(
                        interactionSource = clearInteraction,
                        indication = LocalIndication.current
                    ) { onClear() },
                contentAlignment = Alignment.Center
            ) {
                Icon(NexioIcons.Close, contentDescription = "清除", tint = colors.accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun ClockPickerDialog(initial: Long, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    // 卡片入场保留 NexioDialogCard 自带的 DialogMotion 弹簧；返回 / 取消时按 miuix exit 200ms 收拢后再关闭
    val exit = rememberDialogExitTransition(reduceMotion)
    val cal = Calendar.getInstance().apply { timeInMillis = initial }
    var hour by remember { mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(cal.get(Calendar.MINUTE)) }
    NexioOverlayDialog(onDismissRequest = { exit.dismissThen(onDismiss) }) {
        Box(
            modifier = Modifier.graphicsLayer {
                val t = exit.progress.value.coerceIn(0f, 1f)
                alpha = t
                val s = 0.94f + 0.06f * t
                scaleX = s
                scaleY = s
            }
        ) {
        NexioDialogCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
            // NexioUI NumberPicker 滚轮：24 小时制「时 : 分」
            NexioTimeWheel(
                hour = hour,
                minute = minute,
                onHourChange = { hour = it },
                onMinuteChange = { minute = it },
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                NexioTextButton(
                    text = "取消",
                    onClick = { exit.dismissThen(onDismiss) },
                    color = colors.textSecondary
                )
                NexioButton(
                    text = "确定",
                    onClick = {
                        val result = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        exit.dismissThen { onConfirm(result) }
                    },
                    height = 40.dp,
                    cornerRadius = 14.dp
                )
            }
        }
        }
    }
}

@Composable
private fun <T> OptionDialog(
    title: String,
    options: List<Pair<String, T>>,
    current: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val exit = rememberDialogExitTransition(reduceMotion)
    NexioOverlayDialog(onDismissRequest = { exit.dismissThen(onDismiss) }) {
        Box(
            modifier = Modifier.graphicsLayer {
                val t = exit.progress.value.coerceIn(0f, 1f)
                alpha = t
                val s = 0.94f + 0.06f * t
                scaleX = s
                scaleY = s
            }
        ) {
        NexioDialogCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
            options.forEach { (label, value) ->
                val optionInteraction = remember { MutableInteractionSource() }
                val optionScale = rememberNexioPressScale(optionInteraction, 0.97f)
                val active = value == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = optionScale
                            scaleY = optionScale
                        }
                        .clip(com.shuangxu.todo.ui.nexioui.rememberNexioShape(14.dp))
                        .clickable(
                            interactionSource = optionInteraction,
                            indication = LocalIndication.current
                        ) { exit.dismissThen { onSelect(value) } }
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                    if (active) {
                        Icon(NexioIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        }
    }
}
