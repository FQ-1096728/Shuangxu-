package com.shuangxu.todo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 长按事项后浮现的小型液态玻璃浮窗：编辑 / 复制 / 删除。
 * 使用 Regular 玻璃（capsule），背后内容高斯模糊并压暗；出现时增大 lensing 与轻微放大，
 * 而不是单纯淡入。图标保持单色高对比，仅删除保留红色破坏性语义。
 */
@Composable
fun TodoActionMenu(
    todo: Todo,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current

    var materialized by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { materialized = true }

    val scale by animateFloatAsState(
        targetValue = if (materialized) 1f else 0.88f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1f, stiffness = 520f),
        label = "menu-materialize"
    )
    val alpha by animateFloatAsState(
        targetValue = if (materialized) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(120),
        label = "menu-alpha"
    )

    val glyph = colors.textPrimary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * alpha))
                .clickable(interactionSource = null, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            AppleGlassSurface(
                modifier = Modifier
                    .size(width = 196.dp, height = 58.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    },
                radius = 29.dp,
                glowEnabled = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionIcon(Icons.Rounded.Edit, "编辑", glyph, onEdit)
                    ActionIcon(Icons.Rounded.ContentCopy, "复制", glyph, onDuplicate)
                    ActionIcon(Icons.Rounded.Delete, "删除", colors.danger, onDelete)
                }
            }
        }
    }
}

@Composable
private fun ActionIcon(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "action-press"
    )
    val fill by animateColorAsState(
        targetValue = if (pressed) tint.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(durationMillis = 120),
        label = "action-bg"
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(fill)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}
