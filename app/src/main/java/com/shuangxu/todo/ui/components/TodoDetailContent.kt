package com.shuangxu.todo.ui.components

import androidx.compose.foundation.LocalIndication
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
import com.shuangxu.todo.ui.glass.rememberDialogExitTransition
import com.shuangxu.todo.ui.nexioui.NexioOverlayDialog
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.ShuangxuColors
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatDateFull
import com.shuangxu.todo.util.formatShortDate
import com.shuangxu.todo.util.formatSpanRange
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioDialogCard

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
                icon = NexioIcons.DateRange,
                label = "打卡期",
                value = span,
                valueColor = if (todo.isHabitEnded) colors.danger else null
            )
            lines += DetailLine(
                icon = NexioIcons.LocalFireDepartment,
                label = "打卡记录",
                value = buildString {
                    append("连续 ${todo.habitStreak} 天 · 累计 ${todo.habitTotal} 次")
                    if (todo.isHabitEnded) append(" · 已结束")
                }
            )
            if (todo.hasHabitReminder) {
                lines += DetailLine(NexioIcons.Alarm, "每日提醒", todo.habitRemindText)
            }
        }

        todo.isLongTerm -> {
            val span = if (todo.spanEndDay > 0L) {
                "${formatSpanRange(todo.spanStartDay, todo.spanEndDay)} · 共 ${todo.spanTotalDays} 天"
            } else {
                "${formatShortDate(todo.spanStartDay)} 起"
            }
            lines += DetailLine(
                icon = NexioIcons.DateRange,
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
            lines += DetailLine(NexioIcons.Timelapse, "进度", progress)
            if (todo.hasMilestones) {
                lines += DetailLine(
                    icon = NexioIcons.CheckCircle,
                    label = "里程碑",
                    value = "${todo.milestoneDoneCount}/${todo.milestoneList.size} 已完成" +
                        if (todo.allMilestonesDone) " · 全部达成" else ""
                )
            }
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
                icon = NexioIcons.Schedule,
                label = "时间",
                value = if (todo.isOverdue) "已逾期 · $time" else time,
                valueColor = if (todo.isOverdue) colors.danger else null
            )
            reminderText(todo.reminderMinutes).takeIf { it.isNotBlank() }?.let {
                // 所有事项提醒统一联动系统闹钟，不再区分「通知 / 系统闹钟」两种方式
                lines += DetailLine(
                    NexioIcons.Alarm,
                    "提醒",
                    it + " · 系统闹钟联动"
                )
            }
            repeatText(todo.repeatRule).takeIf { it.isNotBlank() }?.let {
                lines += DetailLine(NexioIcons.Repeat, "重复", it)
            }
        }
    }

    if (todo.done && todo.doneAt > 0L) {
        lines += DetailLine(
            icon = NexioIcons.CheckCircle,
            label = "完成于",
            value = "${formatDateFull(todo.doneAt)} ${formatChineseTime(todo.doneAt)}".trim()
        )
    }
    if (todo.createdAt > 0L) {
        lines += DetailLine(
            icon = NexioIcons.History,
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
                    NexioIcons.Label,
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
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(NexioCornerShape(8.dp))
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
                icon = NexioIcons.Edit,
                text = "修改",
                tint = colors.accent,
                background = colors.accentSoft,
                modifier = Modifier.weight(1f),
                onClick = onEdit
            )
            DetailAction(
                icon = NexioIcons.ContentCopy,
                text = "复制",
                tint = colors.miTextPrimary,
                background = colors.miCardAlt,
                modifier = Modifier.weight(1f),
                onClick = onDuplicate
            )
            DetailAction(
                icon = NexioIcons.Delete,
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
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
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
    // miuix pressDown / pressUp 按压下沉
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.96f)
    Row(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(NexioCornerShape(12.dp))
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
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 删除二次确认：事项与笔记共用 */
@Composable
internal fun DeleteConfirmDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    // 卡片入场保留 NexioDialogCard 自带 DialogMotion 弹簧；返回 / 取消 / 删除按 miuix exit 收拢后再回调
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
        NexioDialogCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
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
                val cancelInteraction = remember { MutableInteractionSource() }
                val cancelScale = rememberNexioPressScale(cancelInteraction, 0.96f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .graphicsLayer {
                            scaleX = cancelScale
                            scaleY = cancelScale
                        }
                        .clip(NexioCornerShape(12.dp))
                        .background(colors.miCardAlt)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = LocalIndication.current
                        ) { exit.dismissThen(onDismiss) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("取消", style = MaterialTheme.typography.labelLarge, color = colors.miTextSecondary)
                }
                val confirmInteraction = remember { MutableInteractionSource() }
                val confirmScale = rememberNexioPressScale(confirmInteraction, 0.96f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .graphicsLayer {
                            scaleX = confirmScale
                            scaleY = confirmScale
                        }
                        .clip(NexioCornerShape(12.dp))
                        .background(colors.danger)
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = LocalIndication.current
                        ) { exit.dismissThen(onConfirm) },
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
}
