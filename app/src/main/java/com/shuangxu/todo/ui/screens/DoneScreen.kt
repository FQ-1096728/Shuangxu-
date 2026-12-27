package com.shuangxu.todo.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.components.TodoItemCard
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.util.rememberListBottomInset

/**
 * 「已完成」页：
 * 顶部是一张中空圆形线条的完成总结（细线圆环进度 + 环心累计完成数），配一句随状态变化的鼓励话语；
 * 下方是已完成事项列表，仍然可以取消完成、展开详情或逐项勾选长期任务的里程碑。
 *
 * @param doneTodos 已完成事项，已按完成时间倒序
 * @param totalCount 参与统计的事项总数（不含打卡任务：打卡没有「完成」这一步）
 * @param todayDoneCount 今天完成的事项数
 */
@Composable
fun DoneScreen(
    doneTodos: List<Todo>,
    totalCount: Int,
    todayDoneCount: Int,
    onToggle: (String) -> Unit,
    onLongClick: (Todo) -> Unit,
    onEdit: (Todo) -> Unit = {},
    onDuplicate: (Todo) -> Unit = {},
    onDelete: (Todo) -> Unit = {},
    /** 勾选 / 取消长期任务的某个里程碑 */
    onToggleMilestone: (Todo, Milestone) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        start = 20.dp,
        end = 20.dp,
        top = 8.dp,
        bottom = rememberListBottomInset()
    ),
    listState: LazyListState = rememberLazyListState()
) {
    // 同一时刻只展开一张，避免整页同时摊开成一堆详情
    var expandedId by rememberSaveable { mutableStateOf("") }

    val row: @Composable LazyItemScope.(Todo) -> Unit = { todo ->
        TodoItemCard(
            todo = todo,
            expanded = expandedId == todo.id,
            onToggle = { onToggle(todo.id) },
            onExpandChange = { open -> expandedId = if (open) todo.id else "" },
            onLongClick = { onLongClick(todo) },
            onEdit = {
                expandedId = ""
                onEdit(todo)
            },
            onDuplicate = { onDuplicate(todo) },
            onDelete = {
                expandedId = ""
                onDelete(todo)
            },
            onToggleMilestone = { milestone -> onToggleMilestone(todo, milestone) },
            modifier = Modifier
                .fillMaxWidth()
                .animateItem()
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "done-summary") {
            DoneSummary(
                doneCount = doneTodos.size,
                totalCount = totalCount,
                todayDoneCount = todayDoneCount
            )
        }
        if (doneTodos.isNotEmpty()) {
            item(key = "done-section") {
                DoneSectionHeader(count = doneTodos.size)
            }
            items(items = doneTodos, key = { it.id }) { todo -> this.row(todo) }
        }
    }
}

/**
 * 完成总结卡：中空圆环（只有描边、没有填充）按完成比例画一段强调色弧线，
 * 环心是累计完成数；下方是鼓励话语与统计说明。
 */
@Composable
private fun DoneSummary(doneCount: Int, totalCount: Int, todayDoneCount: Int) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val ratio = if (totalCount > 0) (doneCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    val ringProgress by animateFloatAsState(
        targetValue = ratio,
        animationSpec = if (reduceMotion) snap() else MiuixMotion.sliderSettling(),
        label = "done-ring-progress"
    )
    val (title, subtitle) = encouragement(doneCount, totalCount, todayDoneCount)

    MiCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    // 轨道：整圈浅灰细线圆环（中空，不填充）
                    drawArc(
                        color = colors.miCardAlt,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // 进度弧：从正上方开始，顺时针画完成比例
                    if (ringProgress > 0.001f) {
                        drawArc(
                            color = colors.accent,
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = doneCount.toString(),
                        style = NexioTheme.textStyles.title1,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (totalCount > 0) "累计完成 / 共 $totalCount 项" else "累计完成",
                        style = NexioTheme.textStyles.caption,
                        color = colors.textSecondary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 一句随状态变化的鼓励话语 + 一行统计说明。
 * 只依据完成数和比例选文案，不随重组跳动。
 */
private fun encouragement(doneCount: Int, totalCount: Int, todayDoneCount: Int): Pair<String, String> {
    val ratio = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f
    val title = when {
        doneCount == 0 -> "万事开头难，先完成一件小事吧"
        totalCount > 0 && doneCount >= totalCount -> "全部完成，今天的你很了不起"
        ratio >= 0.7f -> "已经走过大半，再坚持一下就收尾了"
        ratio >= 0.4f -> "节奏正好，一件一件来"
        todayDoneCount >= 3 -> "今天已经完成 $todayDoneCount 项，状态在线"
        else -> "每一件完成的小事，都在让今天更好"
    }
    val subtitle = if (doneCount == 0) {
        "完成的事项会收录在这里，成为你走过的痕迹"
    } else {
        buildString {
            append("累计完成 $doneCount 项")
            if (totalCount > 0) append(" · 共 $totalCount 项待办")
            if (todayDoneCount > 0) append(" · 今天完成 $todayDoneCount 项")
        }
    }
    return title to subtitle
}

/** 列表小标题：一根细色条 + 名称 + 条数，与今日页分组头同一套样式 */
@Composable
private fun DoneSectionHeader(count: Int) {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(
            Modifier
                .width(3.dp)
                .height(12.dp)
                .clip(NexioCornerShape(2.dp))
                .background(colors.success)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "完成记录",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}
