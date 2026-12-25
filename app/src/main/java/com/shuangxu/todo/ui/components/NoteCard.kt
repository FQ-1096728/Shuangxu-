package com.shuangxu.todo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatDayLabel
import kotlinx.coroutines.delay

/**
 * 笔记卡片。与待办卡同一套骨架与展开动画，但左侧不是「完成」按钮 ——
 * 笔记没有完成概念，那里放一个文档标记，纯视觉，不承担操作。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(16.dp)
    var confirmDelete by remember { mutableStateOf(false) }

    // 与待办卡一致的微交互：卡面轻缩、展开描边与箭头颜色平滑过渡
    val headerInteraction = remember { MutableInteractionSource() }
    val cardPressScale = rememberNexioPressScale(headerInteraction, pressedScale = 0.992f)
    val expandedBorder by animateNexioColor(
        targetValue = if (expanded) colors.accent.copy(alpha = 0.22f) else Color.Transparent,
        durationMillis = 180
    )
    val chevronTint by animateNexioColor(
        targetValue = if (expanded) colors.accent else colors.miTextSecondary
    )

    // 与待办卡一致：展开后把整张卡滚进视野，等高度撑起来再请求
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
                    .clickable(
                        interactionSource = headerInteraction,
                        indication = null
                    ) { onExpandChange(!expanded) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Notes,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (note.pinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "已置顶",
                                tint = colors.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = note.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.miTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    if (note.preview.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = note.preview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.miTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${formatDayLabel(note.updatedAt)} ${formatChineseTime(note.updatedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary
                        )
                        if (note.tags.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            note.tags.take(2).forEach { tag ->
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.miTextSecondary,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.miCardAlt)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))

                val rotation by animateFloatAsState(
                    targetValue = if (expanded) 90f else 0f,
                    animationSpec = if (reduceMotion) spring(stiffness = 20000f)
                    else spring(dampingRatio = 0.82f, stiffness = 640f),
                    label = "note-chevron"
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = chevronTint,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reduceMotion) EnterTransition.None
                else expandVertically(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(durationMillis = 170)),
                exit = if (reduceMotion) ExitTransition.None
                else shrinkVertically(
                    animationSpec = spring(dampingRatio = 1f, stiffness = 720f),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(durationMillis = 120))
            ) {
                NoteDetailContent(
                    note = note,
                    pinned = note.pinned,
                    onTogglePin = onTogglePin,
                    onEdit = onEdit,
                    onDelete = { confirmDelete = true }
                )
            }
        }
    }

    if (confirmDelete) {
        DeleteConfirmDialog(
            title = note.displayTitle,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

/** 展开后的详情：全文、标签、更新时间，以及置顶 / 修改 / 删除 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteDetailContent(
    note: Note,
    pinned: Boolean,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    Column(
        modifier = Modifier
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

        if (note.preview.isNotBlank()) {
            // 摘要只给两行，全文在这里完整展开
            Text(
                text = note.preview,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.miTextPrimary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        } else {
            Text(
                text = "（没有正文）",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textTertiary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        if (note.tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                note.tags.forEach { tag ->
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

        Text(
            text = "更新于 ${formatDayLabel(note.updatedAt)} ${formatChineseTime(note.updatedAt)}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary
        )

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteAction(
                icon = Icons.Rounded.PushPin,
                text = if (pinned) "取消置顶" else "置顶",
                tint = if (pinned) colors.accent else colors.miTextPrimary,
                background = if (pinned) colors.accentSoft else colors.miCardAlt,
                modifier = Modifier.weight(1f),
                onClick = onTogglePin
            )
            NoteAction(
                icon = Icons.Rounded.Edit,
                text = "修改",
                tint = colors.accent,
                background = colors.accentSoft,
                modifier = Modifier.weight(1f),
                onClick = onEdit
            )
            NoteAction(
                icon = Icons.Rounded.Delete,
                text = "删除",
                tint = colors.danger,
                background = colors.danger.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f),
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun NoteAction(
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
        label = "note-action-press"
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
