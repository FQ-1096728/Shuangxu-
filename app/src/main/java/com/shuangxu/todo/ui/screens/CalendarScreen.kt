package com.shuangxu.todo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.rememberListBottomInset
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioIconButton
import com.shuangxu.todo.ui.theme.NexioTheme

/** 某个月偏移量对应的月份第一天（本地时区 0 点） */
private fun monthBase(monthOffset: Int): Calendar = Calendar.getInstance().apply {
    set(Calendar.DAY_OF_MONTH, 1)
    add(Calendar.MONTH, monthOffset)
}

/** 指定月份里某一天 0 点的时间戳 */
private fun dayStartOf(base: Calendar, day: Int): Long = Calendar.getInstance().apply {
    set(base.get(Calendar.YEAR), base.get(Calendar.MONTH), day, 0, 0, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/**
 * 日历页。月份 / 选中日 / 收起状态提升到首页持有：
 * 月份导航条放进首页顶栏的玻璃延伸带（与今日页排序胶囊同一位置），
 * 列表从它下方滚过并被顶栏玻璃渐进模糊。
 */
@Composable
fun CalendarScreen(
    todos: List<Todo>,
    monthOffset: Int,
    onMonthOffsetChange: (Int) -> Unit,
    selectedDay: Int,
    onSelectedDayChange: (Int) -> Unit,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    onToggle: (String) -> Unit,
    onLongClick: (Todo) -> Unit,
    onEdit: (Todo) -> Unit = {},
    onDuplicate: (Todo) -> Unit = {},
    onDelete: (Todo) -> Unit = {},
    /** 勾选 / 取消长期任务的某个里程碑 */
    onToggleMilestone: (Todo, Milestone) -> Unit = { _, _ -> },
    /** 顶栏（状态栏 + 标题 + 玻璃延伸带）占用的高度，内容从这里下方开始 */
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current

    val base = remember(monthOffset) { monthBase(monthOffset) }
    val year = base.get(Calendar.YEAR)
    val month = base.get(Calendar.MONTH)
    val daysInMonth = base.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leading = (base.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7

    // 换月后如果原本选中的日子不存在（比如从 31 号翻到 2 月），退到该月最后一天
    LaunchedEffect(year, month, daysInMonth) {
        if (selectedDay > daysInMonth) onSelectedDayChange(daysInMonth)
    }

    val safeSelectedDay = selectedDay.coerceIn(1, daysInMonth)

    val todayStart = startOfDay(System.currentTimeMillis())

    val cells = buildList<Int?> {
        repeat(leading) { add(null) }
        repeat(daysInMonth) { add(it + 1) }
        while (size % 7 != 0) add(null)
    }

    val selectedStart = remember(safeSelectedDay, year, month) {
        dayStartOf(base, safeSelectedDay)
    }
    // 长期任务会出现在它覆盖的每一天，普通任务只落在主时间那一天
    val selectedTodos = remember(todos, selectedStart) {
        todos.filter { it.occursOn(selectedStart) }
    }

    val listState = rememberLazyListState()

    // 持续上划超过一截就收起日历。索引变化要折算成像素，否则「翻过一整张卡片」
    // 只算 1，永远达不到阈值；方向相反（往下撸）立刻清零，避免来回抖动。
    val collapseAtPx = with(LocalDensity.current) { 24.dp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 宽屏（平板 / 折叠屏展开）改成左右双栏：左边月历，右边当天的列表。
        // 门槛比首页的竖排导航（720dp）略低——双栏本身更宽松，700dp 就放得下。
        val wide = maxWidth >= 700.dp
        // 月历那一栏的宽度：常规平板给 420dp，窗口特别窄时按比例让位给列表
        val paneWidth = minOf(420.dp, maxWidth * 0.45f)

        // 双栏下日历常驻展开，收起手势没有意义，直接把监听停掉
        LaunchedEffect(listState, wide) {
            if (wide) return@LaunchedEffect
            var prevIndex = listState.firstVisibleItemIndex
            var prevOffset = listState.firstVisibleItemScrollOffset
            var lastCollapsed = collapsed
            var pushed = 0f
            snapshotFlow {
                Triple(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    collapsed
                )
            }.collect { (index, offset, isCollapsed) ->
                val delta = (index - prevIndex) * 4000f + (offset - prevOffset)
                prevIndex = index
                prevOffset = offset
                if (isCollapsed != lastCollapsed) {
                    // 收起/展开会改变列表可视高度，位置必然跳一下，重置基准免得误判
                    lastCollapsed = isCollapsed
                    pushed = 0f
                    return@collect
                }
                if (delta > 0f) {
                    pushed += delta
                    if (!isCollapsed && pushed > collapseAtPx) {
                        onCollapsedChange(true)
                        pushed = 0f
                    }
                } else if (delta < 0f) {
                    pushed = 0f
                }
            }
        }

        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset)
                    .padding(start = 20.dp, end = 20.dp)
            ) {
                Column(modifier = Modifier.width(paneWidth).fillMaxHeight()) {
                    Spacer(Modifier.height(6.dp))
                    CalendarMonthGrid(
                        cells = cells,
                        year = year,
                        month = month,
                        todayStart = todayStart,
                        selectedDay = safeSelectedDay,
                        todos = todos,
                        onSelectDay = { onSelectedDayChange(it) }
                    )
                    Spacer(Modifier.height(4.dp))
                    DayHeading(month = month, day = safeSelectedDay, count = selectedTodos.size)
                }

                Spacer(Modifier.width(18.dp))

                TodoListScreen(
                    todos = selectedTodos,
                    emptyText = "这一天没有安排",
                    onToggle = onToggle,
                    onLongClick = onLongClick,
                    onEdit = onEdit,
                    onDuplicate = onDuplicate,
                    onDelete = onDelete,
                    onToggleMilestone = onToggleMilestone,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    listState = listState,
                    contentPadding = PaddingValues(top = 8.dp, bottom = rememberListBottomInset())
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset)
                    .padding(horizontal = 20.dp)
            ) {
                // 月历网格：收起时整块高度归零，列表顶上来
                AnimatedVisibility(
                    visible = !collapsed,
                    enter = miuixMorphEnter(reduceMotion),
                    exit = miuixMorphExit(reduceMotion)
                ) {
                    Column {
                        Spacer(Modifier.height(6.dp))
                        CalendarMonthGrid(
                            cells = cells,
                            year = year,
                            month = month,
                            todayStart = todayStart,
                            selectedDay = safeSelectedDay,
                            todos = todos,
                            onSelectDay = { onSelectedDayChange(it) }
                        )
                        Spacer(Modifier.height(8.dp))
                        DayHeading(month = month, day = safeSelectedDay, count = selectedTodos.size)
                    }
                }

                TodoListScreen(
                    todos = selectedTodos,
                    emptyText = "这一天没有安排",
                    onToggle = onToggle,
                    onLongClick = onLongClick,
                    onEdit = onEdit,
                    onDuplicate = onDuplicate,
                    onDelete = onDelete,
                    onToggleMilestone = onToggleMilestone,
                    modifier = Modifier.weight(1f),
                    listState = listState,
                    // 外框已经留了 20dp，列表不再重复加，卡片才和别的页面齐平；
                    // 底部要给悬浮导航胶囊留出空间
                    contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 8.dp, bottom = rememberListBottomInset())
                )
            }
        }
    }
}

/**
 * 日历页顶栏导航条（放在首页顶栏的玻璃延伸带里，与今日页排序胶囊、全部页筛选带同高同位置）。
 * 左侧上个月、中间年月（收起时显示「月日 · 条数」）、右侧下个月与收起/展开箭头。
 * 点中间标题或箭头都能切换；宽屏双栏下日历常驻展开，传 [toggleEnabled] = false 把箭头去掉。
 */
@Composable
internal fun CalendarNavBar(
    monthOffset: Int,
    selectedDay: Int,
    todos: List<Todo>,
    collapsed: Boolean,
    toggleEnabled: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleCollapsed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val base = remember(monthOffset) { monthBase(monthOffset) }
    val year = base.get(Calendar.YEAR)
    val month = base.get(Calendar.MONTH)
    val daysInMonth = base.getActualMaximum(Calendar.DAY_OF_MONTH)
    val day = selectedDay.coerceIn(1, daysInMonth)
    val selectedStart = remember(year, month, day) { dayStartOf(base, day) }
    val count = remember(todos, selectedStart) { todos.count { it.occursOn(selectedStart) } }
    val monthTitle = "${year}年 ${month + 1}月"
    val dateTitle = "${month + 1}月${day}日 · $count 项"

    val arrowRotation by animateFloatAsState(
        targetValue = if (collapsed) 0f else 180f,
        animationSpec = if (reduceMotion) snap() else MiuixPopupMotion.morph(),
        label = "miuix-calendar-toggle"
    )
    val titleInteraction = remember { MutableInteractionSource() }
    val titleScale = rememberNexioPressScale(
        interactionSource = titleInteraction,
        pressedScale = 0.97f,
        enabled = toggleEnabled
    )
    val titleStyle = if (collapsed) NexioTheme.textStyles.label else NexioTheme.textStyles.title4

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioIconButton(
            icon = NexioIcons.ChevronLeft,
            contentDescription = "上个月",
            onClick = onPrevMonth,
            size = 34.dp,
            iconSize = 19.dp,
            contentColor = colors.textSecondary
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .graphicsLayer {
                    scaleX = titleScale
                    scaleY = titleScale
                }
                .clip(NexioCornerShape(10.dp))
                .clickable(
                    interactionSource = titleInteraction,
                    indication = LocalIndication.current,
                    enabled = toggleEnabled
                ) { onToggleCollapsed() },
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = if (collapsed) dateTitle else monthTitle,
                animationSpec = if (reduceMotion) snap() else MiuixMotion.navContent(),
                label = "miuix-calendar-title"
            ) { title ->
                Text(
                    text = title,
                    style = titleStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        NexioIconButton(
            icon = NexioIcons.ChevronRight,
            contentDescription = "下个月",
            onClick = onNextMonth,
            size = 34.dp,
            iconSize = 19.dp,
            contentColor = colors.textSecondary
        )

        if (toggleEnabled) {
            val toggleInteraction = remember { MutableInteractionSource() }
            val toggleScale = rememberNexioPressScale(toggleInteraction, pressedScale = 0.88f)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = toggleScale
                        scaleY = toggleScale
                    }
                    .size(30.dp)
                    .clip(NexioCapsuleShape)
                    .background(colors.accentSoft)
                    .clickable(
                        interactionSource = toggleInteraction,
                        indication = null
                    ) { onToggleCollapsed() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = NexioIcons.ExpandMore,
                    contentDescription = if (collapsed) "展开日历" else "收起日历",
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp).rotate(arrowRotation)
                )
            }
            Spacer(Modifier.width(2.dp))
        }
    }
}

/** 星期行 + 月历网格，窄屏与宽屏共用 */
@Composable
private fun CalendarMonthGrid(
    cells: List<Int?>,
    year: Int,
    month: Int,
    todayStart: Long,
    selectedDay: Int,
    todos: List<Todo>,
    onSelectDay: (Int) -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current

    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                Text(
                    text = it,
                    color = colors.textTertiary,
                    fontSize = NexioTheme.textStyles.caption.fontSize,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).height(46.dp))
                    } else {
                        val cellStart = Calendar.getInstance().apply {
                            set(year, month, day, 0, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        val isToday = cellStart == todayStart
                        val isSelected = day == selectedDay
                        val hasTodo = todos.any { it.occursOn(cellStart) }
                        // 日期格：选中 / 今天 / 普通底色平滑过渡，按压缩放 + 无波纹
                        val interaction = remember { MutableInteractionSource() }
                        val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.9f)
                        val cellBg by animateNexioColor(
                            targetValue = when {
                                isSelected -> colors.accent
                                isToday -> colors.accentSoft
                                else -> Color.Transparent
                            }
                        )
                        val dayColor by animateNexioColor(
                            targetValue = when {
                                isSelected -> Color.White
                                isToday -> colors.accent
                                else -> colors.textPrimary
                            }
                        )
                        val dotColor by animateNexioColor(
                            targetValue = if (isSelected) Color.White else colors.accent
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .padding(2.dp)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clip(NexioCornerShape(12.dp))
                                .background(cellBg)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null
                                ) { onSelectDay(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = day.toString(),
                                    color = dayColor,
                                    fontSize = NexioTheme.textStyles.body2.fontSize,
                                    fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (hasTodo) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        Modifier.size(4.dp).clip(NexioCapsuleShape)
                                            .background(dotColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 「12 月 7 日 · 3 项」这一行 */
@Composable
private fun DayHeading(month: Int, day: Int, count: Int) {
    val colors = LocalShuangxuColors.current
    Text(
        text = "${month + 1} 月 $day 日 · $count 项",
        style = MaterialTheme.typography.titleMedium,
        color = colors.textSecondary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}
