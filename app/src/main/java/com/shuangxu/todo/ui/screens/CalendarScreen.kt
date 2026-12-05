package com.shuangxu.todo.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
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
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    var monthOffset by remember { mutableIntStateOf(0) }
    val todayStart = startOfDay(System.currentTimeMillis())

    val base = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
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

    var selectedDay by remember { mutableStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }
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

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        MiCard(modifier = Modifier.fillMaxWidth(), radius = 18.dp, color = colors.miCard) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { monthOffset-- }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "上个月", tint = colors.textSecondary)
                }
                Text(
                    text = "${year}年 ${month + 1}月",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = { monthOffset++ }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "下个月", tint = colors.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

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

        Spacer(Modifier.height(6.dp))

        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).height(48.dp))
                    } else {
                        val cellStart = Calendar.getInstance().apply {
                            set(year, month, day, 0, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        val isToday = cellStart == todayStart
                        val isSelected = day == selectedDay && monthOffset == 0
                        val hasTodo = todos.any { it.occursOn(cellStart) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(radius.coerceAtMost(20.dp)))
                                .background(
                                    when {
                                        isSelected -> colors.accent
                                        isToday -> colors.accentSoft
                                        else -> androidx.compose.ui.graphics.Color.Transparent
                                    }
                                )
                                .border(1.dp, if (isToday) colors.accent else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(radius.coerceAtMost(20.dp)))
                                .clickable { selectedDay = day },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = day.toString(),
                                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (hasTodo) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        Modifier.size(4.dp).clip(CircleShape)
                                            .background(if (isSelected) androidx.compose.ui.graphics.Color.White else colors.accent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "${month + 1} 月 $selectedDay 日 · ${selectedTodos.size} 项",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        TodoListScreen(
            todos = selectedTodos,
            emptyText = "这一天没有安排",
            onToggle = onToggle,
            onLongClick = onLongClick,
            onEdit = onEdit,
            onDuplicate = onDuplicate,
            onDelete = onDelete,
            modifier = Modifier.weight(1f)
        )
    }
}
