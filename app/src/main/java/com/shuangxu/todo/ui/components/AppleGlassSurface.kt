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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassEnabled
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 功能层表面（导航胶囊、添加圆钮、浮动操作条）。
 *
 * - 柔光玻璃关闭（默认）：Nexio 风格的半透明中性胶囊，填充取 `bottomBarSurfaceColor`
 *   （浅 50% #FAFAFA、深 60% #242424），不描边，只保留一层轻投影与按压缩放；
 * - 柔光玻璃开启：竖向渐变 + 顶部高光 + 渐变发丝描边 + 更深的柔和投影，
 *   页面彩光会从半透明胶囊里透出来；
 * - 降低透明度 / 高对比度下始终降级为不透明实色 + 1.5dp 实线描边。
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
    val glass = LocalGlassEnabled.current
    val shape = RoundedCornerShape(radius)
    val scale = LocalGlassScale.current

    val glassActive = glass && !reduceTransparency && !highContrast

    val fill = when {
        highContrast -> if (colors.isDark) Color(0xFF141416) else Color.White
        reduceTransparency -> colors.glassNav.copy(alpha = 1f)
        else -> colors.glassNav
    }

    val glassFill = Brush.verticalGradient(
        listOf(
            (if (colors.isDark) Color(0xFF3A3A3E) else Color(0xFFFDFEFF)).copy(alpha = if (colors.isDark) 0.72f else 0.74f),
            (if (colors.isDark) Color(0xFF202024) else Color(0xFFEDF3FF)).copy(alpha = if (colors.isDark) 0.58f else 0.50f)
        )
    )
    val glassSheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.60f),
        0.32f to Color.Transparent
    )
    val glassBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.30f else 1.0f),
            Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.40f),
            (if (colors.isDark) Color.White else Color.Black).copy(alpha = if (colors.isDark) 0.12f else 0.08f)
        )
    )

    // 按压反馈：pointer-down 即生效，临界阻尼收尾
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-press"
    )

    val elevation = (if (colors.isDark) 14.dp else 8.dp) + if (glassActive) 4.dp else 0.dp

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
                .then(
                    if (glassActive) {
                        Modifier
                            .background(glassFill, shape)
                            .background(glassSheen, shape)
                            .border(1.dp, glassBorder, shape)
                    } else {
                        Modifier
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
                    }
                )
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
