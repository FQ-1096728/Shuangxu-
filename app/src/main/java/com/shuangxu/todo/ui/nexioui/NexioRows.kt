package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale

/**
 * NexioUI 偏好设置行（文档第 11 章 `BasicComponent` / `ArrowPreference` 的统一实现）。
 *
 * 设置页与关于页共用同一套行结构：左侧调和浅染图标、标题 + 摘要、右侧箭头 / 展开箭头 / 自定义尾部。
 * 交互统一为「整行按压缩放 0.985 + 淡底高亮」；减弱动态时不做缩放。
 */
@Composable
fun NexioSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    /** 传 null 时按 NexioUI 的纯文字偏好项（如 SwitchPreference）排版，不占图标位 */
    icon: ImageVector? = null,
    iconColor: Color = Color.Unspecified,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    expandable: Boolean = false,
    expanded: Boolean = false
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.985f, enabled = onClick != null)
    val pressed by interaction.collectIsPressedAsState()
    val rowBg by animateNexioColor(
        targetValue = if (onClick != null && pressed) colors.miCardAlt.copy(alpha = 0.55f) else Color.Transparent
    )
    val arrow by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        // 与展开内容同一颗 miuix popupMorph 弹簧（0.82 / 0.33s），箭头与高度同步落位
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
        else MiuixPopupMotion.morph(),
        label = "miuix-setting-row-arrow"
    )
    val shape = rememberNexioShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(rowBg, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction) { onClick() }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 图标底：同色系浅染（深色模式提亮图标），保持 HyperOS 设置项的轻量语汇
        if (icon != null) {
            val chipBg = iconColor.copy(alpha = if (colors.isDark) 0.24f else 0.13f)
            val chipInk = if (colors.isDark) lerp(iconColor, Color.White, 0.28f) else iconColor
            Box(
                Modifier
                    .size(34.dp)
                    .clip(NexioCornerShape(11.dp))
                    .background(chipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = chipInk, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.miTextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.miTextSecondary
                )
            }
        }
        when {
            trailing != null -> trailing()
            expandable -> Icon(
                NexioIcons.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = colors.miTextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = arrow }
            )
            onClick != null -> Icon(
                NexioIcons.ChevronRight,
                contentDescription = null,
                tint = colors.miTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
