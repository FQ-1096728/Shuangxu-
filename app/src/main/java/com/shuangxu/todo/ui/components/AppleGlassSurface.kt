package com.shuangxu.todo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 功能层表面（导航胶囊、添加圆钮、浮动操作条）：Nexio 风格的半透明中性胶囊。
 *
 * - 填充取 NexioUI BottomBar 的 `bottomBarSurfaceColor`：浅 50% #FAFAFA、深 60% #242424；
 * - 不描边，只保留一层轻投影与按压缩放；
 * - 降低透明度 / 高对比度下改为完全不透明并补 1.5dp 实线描边。
 *
 * 仅用于导航栏、添加按钮等功能层控件，不用于列表或卡片等内容层。
 */
@Composable
fun AppleGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    glowEnabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val shape = RoundedCornerShape(radius)
    val scale = LocalGlassScale.current

    val fill = when {
        highContrast -> if (colors.isDark) Color(0xFF141416) else Color.White
        reduceTransparency -> colors.glassNav.copy(alpha = 1f)
        else -> colors.glassNav
    }

    // 按压反馈：pointer-down 即生效，临界阻尼收尾
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-press"
    )

    val elevation = if (colors.isDark) 14.dp else 8.dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (glowEnabled && !highContrast) {
                    Modifier.shadow(
                        elevation = shadowElevation(elevation, scale),
                        shape = shape,
                        clip = false,
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow
                    )
                } else Modifier
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(fill, shape)
                .then(
                    if (highContrast) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = if (colors.isDark) Color.White else Color.Black,
                            shape = shape
                        )
                    } else Modifier
                )
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
