package com.shuangxu.todo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * Nexio / HyperOS 风格开关：48 × 26dp 轨道、20dp 白色圆形 thumb、四周 3dp 内边距。
 *
 * 取值对齐 NexioUI `SwitchDefaults`（COUI 样式）：
 * - 打开时轨道用主题强调蓝（#3482FF / #277AF7），关闭时浅色 #E5E5E5、深色 #505050；
 * - thumb 始终白色并带一层极轻阴影；
 * - 切换走与 Nexio 一致的临界阻尼弹簧，减少动态效果时立即落位。
 */
@Composable
fun NexioSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> if (checked) colors.accent.copy(alpha = 0.3f) else (if (colors.isDark) Color(0x80505050) else Color(0x80E5E5E5))
            checked -> colors.accent
            else -> if (colors.isDark) Color(0xFF505050) else Color(0xFFE5E5E5)
        },
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 600f),
        label = "nexio-switch-track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 25.dp else 3.dp,
        animationSpec = if (reduceMotion) spring(stiffness = 100000f) else spring(dampingRatio = 0.78f, stiffness = 560f),
        label = "nexio-switch-thumb"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nexio-switch-press"
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 26.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(elevation = 2.dp, shape = CircleShape, clip = false, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * NexioUI 滑杆配色：强调蓝已走轨道 + 6% / 10% 中性底轨 + 白色 thumb。
 * 轨道仍用 Material3 Slider 本体，只统一颜色口径。
 */
@Composable
fun nexioSliderColors(): SliderColors {
    val colors = LocalShuangxuColors.current
    return SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = colors.accent,
        activeTickColor = Color.Transparent,
        inactiveTrackColor = colors.glassTrack,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = Color.White.copy(alpha = 0.8f),
        disabledActiveTrackColor = colors.accent.copy(alpha = 0.3f),
        disabledInactiveTrackColor = colors.glassTrack.copy(alpha = 0.6f)
    )
}
