package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.ShuangxuColors
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatDateFull
import com.shuangxu.todo.util.formatShortDate
import com.shuangxu.todo.util.formatSpanRange

/** 详情里的一行：图标 + 字段名 + 取值 */
private data class DetailLine(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val valueColor: Color? = null
)

private fun reminderText(minutes: Int): String = when {
    minutes < 0 -> ""
    minutes == 0 -> "准时提醒"
    minutes % 1440 == 0 -> "提前 ${minutes / 1440} 天提醒"
    minutes % 60 == 0 -> "提前 ${minutes / 60} 小时提醒"
    else -> "提前 $minutes 分钟提醒"
}

private fun repeatText(rule: String): String = when (rule) {
    "daily" -> "每天"
    "weekly" -> "每周"
    "monthly" -> "每月"
    "workday" -> "工作日"
    else -> ""
}

/** 按任务类型拼出要展示的字段，避免详情面板里堆一堆 if/else */
private fun detailLines(todo: Todo, colors: ShuangxuColors): List<DetailLine> {
    val lines = mutableListOf<DetailLine>()

    when {
        todo.isHabit -> {
            val span = when {
                todo.spanStartDay > 0L && todo.spanEndDay > 0L ->
                    "${formatSpanRange(todo.spanStartDay, todo.spanEndDay)} · 共 ${todo.spanTotalDays} 天"
                todo.spanStartDay > 0L -> "${formatShortDate(todo.spanStartDay)} 起 · 长期坚持"
                else -> "长期坚持 · 不限日期"
            }
            lines += DetailLine(
                icon = Icons.Rounded.DateRange,
                label = "打卡期",
                value = span,
                valueColor = if (todo.isHabitEnded) colors.danger else null
            )
            lines += DetailLine(
                icon = Icons.Rounded.LocalFireDepartment,
                label = "打卡记录",
                value = buildString {
                    append("连续 ${todo.habitStreak} 天 · 累计 ${todo.habitTotal} 次")
                    if (todo.isHabitEnded) append(" · 已结束")
                }
            )
            if (todo.hasHabitReminder) {
                lines += DetailLine(Icons.Rounded.Alarm, "每日提醒", todo.habitRemindText)
            }
        }

        todo.isLongTerm -> {
            val span = if (todo.spanEndDay > 0L) {
                "${formatSpanRange(todo.spanStartDay, todo.spanEndDay)} · 共 ${todo.spanTotalDays} 天"
            } else {
                "${formatShortDate(todo.spanStartDay)} 起"
            }
            lines += DetailLine(
                icon = Icons.Rounded.DateRange,
                label = "周期",
                value = span,
                valueColor = if (todo.isSpanOverdue) colors.danger else null
            )
            val progress = when {
                todo.isSpanOverdue -> "已结束"
                todo.spanDayIndex == 0 -> "未开始"
                todo.spanTotalDays > 0 -> "第 ${todo.spanDayIndex}/${todo.spanTotalDays} 天 · 还剩 ${todo.spanDaysLeft} 天"
                else -> "第 ${todo.spanDayIndex} 天"
            }
            lines += DetailLine(Icons.Rounded.Timelapse, "进度", progress)
        }

        else -> {
            val time = when {
                todo.startAt > 0L && todo.allDay -> "${formatDateFull(todo.startAt)} · 全天"
                todo.startAt > 0L ->
                    "${formatDateFull(todo.startAt)} ${formatChineseTime(todo.startAt)} – ${formatChineseTime(todo.endAt)}"
                todo.dueAt > 0L -> "${formatDateFull(todo.dueAt)} ${formatChineseTime(todo.dueAt)}".trim()
                else -> "未设定日期"
            }
            lines += DetailLine(
                icon = Icons.Rounded.Schedule,
                label = "时间",
                value = if (todo.isOverdue) "已逾期 · $time" else time,
                valueColor = if (todo.isOverdue) colors.danger else null
            )
            reminderText(todo.reminderMinutes).takeIf { it.isNotBlank() }?.let {
                // 提醒方式写进同一行：不用再翻到新建页确认它是「通知」还是「闹钟」
                val suffix = if (todo.isSystemAlarm) " · 系统闹钟" else ""
                lines += DetailLine(
                    if (todo.isSystemAlarm) Icons.Rounded.Alarm else Icons.Rounded.NotificationsActive,
                    "提醒",
                    it + suffix
                )
            }
            repeatText(todo.repeatRule).takeIf { it.isNotBlank() }?.let {
                lines += DetailLine(Icons.Rounded.Repeat, "重复", it)
            }
        }
    }

    if (todo.done && todo.doneAt > 0L) {
        lines += DetailLine(
            icon = Icons.Rounded.CheckCircle,
            label = "完成于",
            value = "${formatDateFull(todo.doneAt)} ${formatChineseTime(todo.doneAt)}".trim()
        )
    }
    if (todo.createdAt > 0L) {
        lines += DetailLine(
            icon = Icons.Rounded.History,
            label = "创建于",
            value = "${formatDateFull(todo.createdAt)} ${formatChineseTime(todo.createdAt)}".trim()
        )
    }
    return lines
}

/**
 * 卡片向下展开的详情：完整备注、时间/提醒/重复、标签、创建与完成时间，底部三个操作。
 * 只做展示与回调，删除确认放在这里，避免列表层为每张卡片各留一份状态。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodoDetailContent(
    todo: Todo,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.miDivider)
        )
        Spacer(Modifier.height(12.dp))

        if (todo.note.isNotBlank()) {
            Text(
                text = todo.note,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.miTextPrimary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        detailLines(todo, colors).forEach { line ->
            DetailLineRow(line = line, colors = colors)
            Spacer(Modifier.height(8.dp))
        }

        if (todo.tags.isNotEmpty()) {
            Row(modifier = Modifier.padding(top = 2.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.Label,
                    contentDescription = null,
                    tint = colors.miTextSecondary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(15.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "标签",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .width(52.dp)
                )
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    todo.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.miTextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.miCardAlt)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailAction(
                icon = Icons.Rounded.Edit,
                text = "修改",
                tint = colors.accent,
                background = colors.accentSoft,
                modifier = Modifier.weight(1f),
                onClick = onEdit
            )
            DetailAction(
                icon = Icons.Rounded.ContentCopy,
                text = "复制",
                tint = colors.miTextPrimary,
                background = colors.miCardAlt,
                modifier = Modifier.weight(1f),
                onClick = onDuplicate
            )
            DetailAction(
                icon = Icons.Rounded.Delete,
                text = "删除",
                tint = colors.danger,
                background = colors.danger.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f),
                onClick = { confirmDelete = true }
            )
        }
    }

    if (confirmDelete) {
        DeleteConfirmDialog(
            title = todo.title,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

@Composable
private fun DetailLineRow(line: DetailLine, colors: ShuangxuColors) {
    Row {
        Icon(
            imageVector = line.icon,
            contentDescription = null,
            tint = colors.miTextSecondary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = line.label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary,
            modifier = Modifier
                .padding(top = 2.dp)
                .width(52.dp)
        )
        Text(
            text = line.value,
            style = MaterialTheme.typography.bodyMedium,
            color = line.valueColor ?: colors.miTextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailAction(
    icon: ImageVector,
    text: String,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "detail-action-press"
    )
    Row(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            fontWeight = FontWeight.Medium
        )
    }
}

/** 删除二次确认：事项与笔记共用 */
@Composable
internal fun DeleteConfirmDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = LocalShuangxuColors.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.miCard)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = "删除事项",
                style = MaterialTheme.typography.titleMedium,
                color = colors.miTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "「$title」删除后无法恢复。",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.miTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.miCardAlt)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("取消", style = MaterialTheme.typography.labelLarge, color = colors.miTextSecondary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.danger)
                        .clickable { onConfirm() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "删除",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
