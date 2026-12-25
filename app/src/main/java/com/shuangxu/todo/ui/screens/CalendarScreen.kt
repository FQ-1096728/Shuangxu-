package com.shuangxu.todo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.rememberListBottomInset
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar

@Composable
fun CalendarScreen(
    todos: List<Todo>,
    onToggle: (String) -> Unit,
    onLongClick: (Todo) -> Unit,
    onEdit: (Todo) -> Unit = {},
    onDuplicate: (Todo) -> Unit = {},
    onDelete: (Todo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current

    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var selectedDay by rememberSaveable {
        mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH))
    }
    // 日历是否收成一行：列表上划时自动收起，点箭头按钮恢复
    var collapsed by rememberSaveable { mutableStateOf(false) }

    val todayStart = startOfDay(System.currentTimeMillis())

    val base = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
    }
    val year = base.get(Calendar.YEAR)
    val month = base.get(Calendar.MONTH)
    val daysInMonth = base.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leading = (base.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7

    // 换月后如果原本选中的日子不存在（比如从 31 号翻到 2 月），退到该月最后一天
    LaunchedEffect(year, month, daysInMonth) {
        if (selectedDay > daysInMonth) selectedDay = daysInMonth
    }

    val cells = buildList<Int?> {
        repeat(leading) { add(null) }
        repeat(daysInMonth) { add(it + 1) }
        while (size % 7 != 0) add(null)
    }

    val selectedStart = remember(selectedDay, year, month) {
        Calendar.getInstance().apply {
            set(year, month, selectedDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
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
                        collapsed = true
                        pushed = 0f
                    }
                } else if (delta < 0f) {
                    pushed = 0f
                }
            }
        }

        if (wide) {
            Row(modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp)) {
                Column(modifier = Modifier.width(paneWidth).fillMaxHeight()) {
                    CalendarHeader(
                        monthTitle = "${year}年 ${month + 1}月",
                        dateTitle = "${month + 1}月${selectedDay}日 · ${selectedTodos.size} 项",
                        collapsed = false,
                        toggleEnabled = false,
                        reduceMotion = reduceMotion,
                        onPrevMonth = { monthOffset-- },
                        onNextMonth = { monthOffset++ },
                        onToggle = {}
                    )
                    Spacer(Modifier.height(8.dp))
                    CalendarMonthGrid(
                        cells = cells,
                        year = year,
                        month = month,
                        todayStart = todayStart,
                        selectedDay = selectedDay,
                        todos = todos,
                        onSelectDay = { selectedDay = it }
                    )
                    Spacer(Modifier.height(4.dp))
                    DayHeading(month = month, day = selectedDay, count = selectedTodos.size)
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
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    listState = listState,
                    contentPadding = PaddingValues(top = 8.dp, bottom = rememberListBottomInset())
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                CalendarHeader(
                    monthTitle = "${year}年 ${month + 1}月",
                    dateTitle = "${month + 1}月${selectedDay}日 · ${selectedTodos.size} 项",
                    collapsed = collapsed,
                    reduceMotion = reduceMotion,
                    onPrevMonth = { monthOffset-- },
                    onNextMonth = { monthOffset++ },
                    onToggle = { collapsed = !collapsed }
                )

                // 月历网格：收起时整块高度归零，列表顶上来
                AnimatedVisibility(
                    visible = !collapsed,
                    enter = expandVertically(
                        animationSpec = tween(if (reduceMotion) 0 else 240),
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(if (reduceMotion) 0 else 160)),
                    exit = shrinkVertically(
                        animationSpec = tween(if (reduceMotion) 0 else 200),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(if (reduceMotion) 0 else 120))
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        CalendarMonthGrid(
                            cells = cells,
                            year = year,
                            month = month,
                            todayStart = todayStart,
                            selectedDay = selectedDay,
                            todos = todos,
                            onSelectDay = { selectedDay = it }
                        )
                        Spacer(Modifier.height(8.dp))
                        DayHeading(month = month, day = selectedDay, count = selectedTodos.size)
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
                    fontSize = 12.sp,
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
                            },
                            durationMillis = 180
                        )
                        val dayColor by animateNexioColor(
                            targetValue = when {
                                isSelected -> Color.White
                                isToday -> colors.accent
                                else -> colors.textPrimary
                            },
                            durationMillis = 180
                        )
                        val dotColor by animateNexioColor(
                            targetValue = if (isSelected) Color.White else colors.accent,
                            durationMillis = 180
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
                                .clip(RoundedCornerShape(12.dp))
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
                                    fontSize = 14.sp,
                                    fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (hasTodo) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        Modifier.size(4.dp).clip(CircleShape)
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

/**
 * 日历顶栏。展开时显示年月，收起时显示「月日 · 条数」，右侧箭头随状态翻面
 * （收起为下箭头，展开为上箭头），点标题或箭头都能切换。
 * 宽屏双栏下日历不会被收起，传 [toggleEnabled] = false 把箭头去掉。
 */
@Composable
private fun CalendarHeader(
    monthTitle: String,
    dateTitle: String,
    collapsed: Boolean,
    reduceMotion: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggle: () -> Unit,
    toggleEnabled: Boolean = true
) {
    val colors = LocalShuangxuColors.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (collapsed) 0f else 180f,
        animationSpec = tween(if (reduceMotion) 0 else 220),
        label = "calendarToggle"
    )

    MiCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevMonth, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = "上个月",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .then(if (toggleEnabled) Modifier.clickable(onClick = onToggle) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = if (collapsed) dateTitle else monthTitle,
                    animationSpec = tween(if (reduceMotion) 0 else 160),
                    label = "calendarTitle"
                ) { title ->
                    Text(
                        text = title,
                        fontSize = if (collapsed) 15.sp else 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            IconButton(onClick = onNextMonth, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "下个月",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (toggleEnabled) {
                val toggleInteraction = remember { MutableInteractionSource() }
                val toggleScale = rememberNexioPressScale(toggleInteraction, pressedScale = 0.88f)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = toggleScale
                            scaleY = toggleScale
                        }
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft)
                        .clickable(
                            interactionSource = toggleInteraction,
                            indication = null
                        ) { onToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (collapsed) "展开日历" else "收起日历",
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp).rotate(arrowRotation)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
