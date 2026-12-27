package com.shuangxu.todo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatDueTime
import com.shuangxu.todo.util.formatShortDate
import com.shuangxu.todo.util.formatSpanRange
import kotlinx.coroutines.delay
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape

/**
 * 小米官方风格的待办卡片：纯色深灰圆角分组卡片。
 *
 * 交互分成两块，互不干扰：
 * - 左侧固定按钮（[CompleteButton]）＝ 完成 / 打卡，按一下立刻生效；
 * - 卡片其余区域点击 = 向下展开详情（[TodoDetailContent]），里面再放修改 / 复制 / 删除。
 *
 * 展开状态由列表统一持有（同一时刻只展开一张），卡片本身只负责渲染与回调，
 * 这样列表滚动回收 item 时状态不会丢。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TodoItemCard(
    todo: Todo,
    onToggle: () -> Unit,
    onLongClick: () -> Unit = {},
    expanded: Boolean = false,
    onExpandChange: (Boolean) -> Unit = {},
    onEdit: () -> Unit = {},
    onDuplicate: () -> Unit = {},
    onDelete: () -> Unit = {},
    /** 勾选 / 取消长期任务的某一个里程碑（逐项完成，不进入卡片展开逻辑） */
    onToggleMilestone: (Milestone) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val shape = NexioCornerShape(16.dp)
    val priorityColor = when (todo.priority) {
        0 -> colors.priorityHigh
        1 -> colors.priorityMedium
        else -> colors.priorityLow
    }

    // 按压反馈：整张卡片轻缩一下 + 展开描边 / 标题 / 箭头颜色平滑过渡
    val headerInteraction = remember { MutableInteractionSource() }
    val cardPressScale = rememberNexioPressScale(headerInteraction, pressedScale = 0.992f)
    val expandedBorder by animateNexioColor(
        targetValue = if (expanded) colors.accent.copy(alpha = 0.22f) else Color.Transparent
    )
    val titleColor by animateNexioColor(
        targetValue = if (todo.done) colors.miTextSecondary else colors.miTextPrimary
    )
    val chevronTint by animateNexioColor(
        targetValue = if (expanded) colors.accent else colors.miTextSecondary
    )

    // 靠屏幕底部的卡片展开后会被边缘切掉一半，展开时把它整块滚进视野。
    // 等动画把高度撑起来再请求，否则按旧高度滚动，滚动结果仍然看不全。
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(expanded) {
        if (expanded) {
            if (!reduceMotion) delay(240)
            runCatching { bringIntoView.bringIntoView() }
        }
    }

    MiCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardPressScale
                scaleY = cardPressScale
            }
            .bringIntoViewRequester(bringIntoView)
            .border(1.dp, expandedBorder, shape),
        radius = 20.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = headerInteraction,
                        // 不要整面水波纹：展开本身就是最直接的反馈，波纹反而糊住内容
                        indication = null,
                        onClick = { onExpandChange(!expanded) },
                        onLongClick = onLongClick
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompleteButton(todo = todo, priorityColor = priorityColor, onToggle = onToggle)

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (todo.pinned) {
                            Icon(
                                NexioIcons.PushPin,
                                contentDescription = "置顶",
                                tint = colors.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = todo.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = titleColor,
                            textDecoration = if (todo.done) TextDecoration.LineThrough else null,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!todo.done && (todo.isLongTerm || todo.isHabit)) {
                            Spacer(Modifier.width(6.dp))
                            KindBadge(text = if (todo.isHabit) "打卡" else "长期")
                        }
                    }
                    if (todo.note.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            todo.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.miTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    when {
                        todo.isHabit -> HabitMeta(todo)
                        todo.isLongTerm -> LongTermMeta(todo)
                        else -> DueMeta(todo)
                    }

                    if (todo.tags.isNotEmpty()) {
                        Spacer(Modifier.height(5.dp))
                        // 用 FlowRow：标签多了自动换到下一行，单个标签保持单行不竖排
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            todo.tags.take(3).forEach { tag ->
                                Text(
                                    "#$tag",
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
                }

                Spacer(Modifier.width(6.dp))

                // 箭头与展开内容共用 miuix popupMorph 弹簧（0.82 / 0.33s），同时落位
                val rotation by animateFloatAsState(
                    targetValue = if (expanded) 90f else 0f,
                    animationSpec = if (reduceMotion) snap() else MiuixPopupMotion.morph(),
                    label = "miuix-chevron-rotate"
                )
                Icon(
                    imageVector = NexioIcons.ChevronRight,
                    contentDescription = if (expanded) "收起详情" else "展开详情",
                    tint = chevronTint,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }

            // 里程碑拆解：放在可展开头部之外，点某一步只勾选那一步，不会顺带展开卡片
            if (todo.isLongTerm && todo.hasMilestones) {
                MilestoneList(
                    todo = todo,
                    onToggleMilestone = onToggleMilestone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 66.dp, end = 14.dp, bottom = 12.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = miuixMorphEnter(reduceMotion),
                exit = miuixMorphExit(reduceMotion)
            ) {
                TodoDetailContent(
                    todo = todo,
                    onEdit = onEdit,
                    onDuplicate = onDuplicate,
                    onDelete = onDelete
                )
            }
        }
    }
}

/**
 * 左侧固定按钮：按优先级上色，点一下即完成（打卡则是打今天的卡）。
 * 这是整张卡片里唯一触发「完成」的地方，避免以前「点哪都能完成」的误触。
 */
@Composable
private fun CompleteButton(todo: Todo, priorityColor: Color, onToggle: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val habit = todo.isHabit
    val checked = if (habit) todo.isCheckedInToday else todo.done
    val shape: Shape = if (habit) NexioCapsuleShape else NexioCornerShape(13.dp)

    val interaction = remember { MutableInteractionSource() }
    // miuix pressDown / pressUp 按压；勾选切换走 GlassMotion.scaleIn 弹性落位
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.9f)
    val settleScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = if (reduceMotion) snap() else MiuixMotion.scaleIn(),
        label = "miuix-complete-settle"
    )

    val fill by animateNexioColor(
        targetValue = when {
            habit && !checked -> Color.Transparent
            checked -> colors.accent
            else -> priorityColor
        }
    )
    val glyph by animateNexioColor(
        targetValue = when {
            checked -> Color.White
            habit -> colors.accent.copy(alpha = 0.5f)
            else -> Color.White.copy(alpha = 0.92f)
        }
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.86f,
        animationSpec = if (reduceMotion) snap() else MiuixMotion.scaleIn(),
        label = "miuix-complete-check-pop"
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = pressScale * settleScale
                scaleY = pressScale * settleScale
            }
            .clip(shape)
            .background(fill)
            .then(
                when {
                    // 打卡未完成：空心环
                    habit && !checked -> Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.45f), shape)
                    // 实心按钮补一道上缘高光，避免纯色块显得死板
                    else -> Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                }
            )
            .clickable(interactionSource = interaction, indication = null) { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = NexioIcons.Check,
            contentDescription = when {
                habit && checked -> "取消今日打卡"
                habit -> "今日打卡"
                checked -> "取消完成"
                else -> "标记完成"
            },
            tint = glyph,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
        )
    }
}

/** 单次任务的时间行：全天 / 时间段 / 单点时间，逾期标红 */
@Composable
private fun DueMeta(todo: Todo) {
    val colors = LocalShuangxuColors.current
    val due = when {
        todo.startAt > 0L && todo.allDay -> "${formatShortDate(todo.startAt)} · 全天"
        todo.startAt > 0L -> "${formatShortDate(todo.startAt)} ${formatChineseTime(todo.startAt)}-${formatChineseTime(todo.endAt)}"
        else -> formatDueTime(todo.dueAt)
    }
    if (due.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
            if (todo.isOverdue) "已逾期 · $due" else due,
            style = MaterialTheme.typography.labelMedium,
            color = if (todo.isOverdue) colors.danger else colors.accent
        )
    }
}

@Composable
private fun KindBadge(text: String) {
    val colors = LocalShuangxuColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = colors.accent,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(NexioCornerShape(6.dp))
            .background(colors.accentSoft)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitMeta(todo: Todo) {
    val colors = LocalShuangxuColors.current
    val checked = todo.isCheckedInToday
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        // 左侧文案放进 FlowRow：一行放不下就整体换行，不再把后半段压成一字一行
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (todo.habitStreak > 0) "连续 ${todo.habitStreak} 天" else "开始打卡",
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
            if (todo.habitTotal > 0) {
                Text(
                    text = "累计 ${todo.habitTotal} 次",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.miTextSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                todo.isHabitEnded -> "打卡期已结束"
                checked -> "今日已打卡"
                else -> "今日待打卡"
            },
            style = MaterialTheme.typography.labelMedium,
            color = when {
                todo.isHabitEnded -> colors.danger
                checked -> colors.success
                else -> colors.miTextSecondary
            },
            maxLines = 1,
            softWrap = false
        )
    }
    if (todo.spanEndDay > 0L && todo.spanStartDay > 0L || todo.hasHabitReminder) {
        Spacer(Modifier.height(3.dp))
        Text(
            text = buildString {
                if (todo.spanEndDay > 0L && todo.spanStartDay > 0L) {
                    append("打卡期 ${formatSpanRange(todo.spanStartDay, todo.spanEndDay)}")
                }
                if (todo.hasHabitReminder) {
                    if (isNotEmpty()) append(" · ")
                    append("${todo.habitRemindText} 提醒")
                }
            },
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LongTermMeta(todo: Todo) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    // 有里程碑拆解时，进度条反映「里程碑完成了几步」，而不是时间过了多少
    val byMilestones = todo.hasMilestones
    val targetProgress = if (byMilestones) todo.milestoneProgress else todo.spanProgress
    // 进度推进与颜色切换做平滑过渡，不直接把宽度硬跳
    val progress by animateFloatAsState(
        targetValue = targetProgress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) snap() else MiuixMotion.sliderSettling(),
        label = "miuix-span-progress"
    )
    val barColor by animateNexioColor(
        targetValue = when {
            byMilestones && todo.allMilestonesDone -> colors.success
            !byMilestones && todo.isSpanOverdue -> colors.danger
            else -> colors.accent
        }
    )
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.Top) {
        // 周期 / 天数 / 里程碑信息整体可换行，避免窄卡片里被挤成竖排
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = formatSpanRange(todo.spanStartDay, todo.spanEndDay),
                style = MaterialTheme.typography.labelMedium,
                color = if (!byMilestones && todo.isSpanOverdue) colors.danger else colors.accent,
                maxLines = 1,
                softWrap = false
            )
            val dayInfo = when {
                todo.isSpanOverdue -> "已结束"
                todo.spanDayIndex == 0 -> "未开始"
                todo.spanTotalDays > 0 -> "第 ${todo.spanDayIndex}/${todo.spanTotalDays} 天"
                else -> "第 ${todo.spanDayIndex} 天"
            }
            if (dayInfo.isNotBlank()) {
                Text(
                    text = dayInfo,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.miTextSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (byMilestones) {
                Text(
                    text = "里程碑 ${todo.milestoneDoneCount}/${todo.milestoneList.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (todo.allMilestonesDone) colors.success else colors.accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        val left = todo.spanDaysLeft
        if (left > 0 && !todo.isSpanOverdue) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = "剩 $left 天",
                style = MaterialTheme.typography.labelMedium,
                color = colors.miTextSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
    Spacer(Modifier.height(7.dp))
    // 进度条：周期越往后越长，比只写「第 3/30 天」更容易一眼判断节奏
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(NexioCornerShape(2.dp))
            .background(colors.miCardAlt)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .fillMaxHeight()
                .clip(NexioCornerShape(2.dp))
                .background(barColor)
        )
    }
}

/**
 * 长期任务的里程碑清单：每一步一行，左侧圆形勾选圈、右侧标题，点整行切换完成状态。
 * 已完成的步骤加删除线并淡为次文字色；全部勾完时整条清单收束为成功色。
 */
@Composable
private fun MilestoneList(
    todo: Todo,
    onToggleMilestone: (Milestone) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        todo.milestoneList.forEach { milestone ->
            key(milestone.id) {
            val interaction = remember { MutableInteractionSource() }
            val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.98f)
            val circleColor by animateNexioColor(
                targetValue = if (milestone.done) colors.success else colors.textTertiary.copy(alpha = 0.55f)
            )
            val titleColor by animateNexioColor(
                targetValue = if (milestone.done) colors.miTextSecondary else colors.miTextPrimary
            )
            val checkScale by animateFloatAsState(
                targetValue = if (milestone.done) 1f else 0.7f,
                animationSpec = if (reduceMotion) snap() else MiuixMotion.scaleIn(),
                label = "miuix-milestone-check"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(NexioCornerShape(10.dp))
                    .background(if (milestone.done) Color.Transparent else colors.miCardAlt.copy(alpha = 0.7f))
                    .clickable(interactionSource = interaction, indication = null) { onToggleMilestone(milestone) }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 中空圆形勾选圈：未完成只有描边，完成后填充成功色并弹出对勾
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(NexioCapsuleShape)
                        .background(if (milestone.done) circleColor else Color.Transparent)
                        .then(
                            if (milestone.done) Modifier
                            else Modifier.border(1.5.dp, circleColor, NexioCapsuleShape)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (milestone.done) {
                        Icon(
                            imageVector = NexioIcons.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(13.dp)
                                .graphicsLayer {
                                    scaleX = checkScale
                                    scaleY = checkScale
                                }
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = titleColor,
                    textDecoration = if (milestone.done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            }
        }
    }
}
