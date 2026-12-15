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
 * 功能层表面（导航胶囊、添加圆钮）：小米官方风格实色胶囊。
 *
 * v1.2.1 起改为：
 * - 实色填充：浅色纯白、深色深灰，靠轻投影与淡描边从底面分离；
 * - 不做顶部透镜高光、不做触点发光，按压只保留轻微缩放反馈；
 * - 减弱透明度 / 高对比度下填充完全不透明，并给出明确描边。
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
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-press"
    )

    val elevation = if (colors.isDark) 8.dp else 6.dp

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
                .border(
                    width = if (highContrast) 1.5.dp else 1.dp,
                    color = when {
                        highContrast -> if (colors.isDark) Color.White else Color.Black
                        else -> colors.glassBorder.copy(
                            alpha = (colors.glassBorder.alpha * glassGain(scale)).coerceIn(0f, 1f)
                        )
                    },
                    shape = shape
                )
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
