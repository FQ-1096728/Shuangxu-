package com.shuangxu.todo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import kotlinx.coroutines.flow.collect

/**
 * 苹果液态玻璃材质（功能层专用）。
 *
 * 规范要求：
 * - 玻璃没有自己的颜色，颜色来自背后的内容；这里只用中性近白 / 近黑半透明层。
 * - 不叠加第二层玻璃：内高光、透镜描边、触点发光都画在同一个表面上。
 * - 按压即时反馈：按下立即缩小并从触点发光；弹簧临界阻尼，不弹跳。
 * - 减弱透明度 / 高对比度下转为更实、更可辨的填充与明确描边。
 *
 * 仅用于导航栏、添加按钮、长按浮窗等功能层控件，绝不用于列表或卡片等内容层。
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

    // 玻璃本身不带色相：浅色近白、深色近黑，颜色由背后内容透出
    val base = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFFAFAFC)
    val fillAlpha = when {
        highContrast -> 1f
        reduceTransparency -> if (colors.isDark) 0.94f else 0.96f
        colors.isDark -> 0.76f
        else -> 0.82f
    }

    // 按压反馈：pointer-down 即生效，临界阻尼收尾
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "glass-press"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (pressed && glowEnabled && !reduceTransparency && !highContrast) 1f else 0f,
        animationSpec = tween(140),
        label = "glass-touch-glow"
    )

    // 触点位置：按下点记录在组件局部坐标里，松手/取消后归零
    val touchPoint by produceState<Offset?>(initialValue = null, key1 = source) {
        source.interactions.collect { interaction ->
            value = when (interaction) {
                is PressInteraction.Press -> interaction.pressPosition
                is PressInteraction.Release, is PressInteraction.Cancel -> null
                else -> value
            }
        }
    }

    val shadowColor = if (colors.isDark) Color(0x99000000) else Color(0x24000000)
    val elevation = if (colors.isDark) 18.dp else 12.dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (glowEnabled && !highContrast) {
                    Modifier.shadow(elevation, shape, ambientColor = shadowColor, spotColor = shadowColor)
                } else Modifier
            )
    ) {
        // 单一表面：中性半透明填充 + 内高光 + 触点发光 + 透镜描边
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(base.copy(alpha = fillAlpha))
                .drawBehind {
                    if (glowAlpha > 0f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (colors.isDark) Color(0x33FFFFFF) else Color(0x66FFFFFF),
                                    Color.Transparent
                                ),
                                center = touchPoint ?: Offset(size.width / 2f, size.height / 3f),
                                radius = maxOf(size.width, size.height) * 0.85f
                            ),
                            alpha = glowAlpha
                        )
                    }
                    if (!highContrast && !reduceTransparency) {
                        // 顶部透镜高光：只在边缘留一条亮线，不做整面反光
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    if (colors.isDark) Color(0x66FFFFFF) else Color(0xD9FFFFFF),
                                    Color.Transparent
                                )
                            ),
                            size = Size(size.width, 2f)
                        )
                    }
                }
                .border(
                    width = if (highContrast) 1.5.dp else 1.dp,
                    brush = if (highContrast) {
                        val edge = if (colors.isDark) Color.White else Color.Black
                        Brush.linearGradient(listOf(edge, edge))
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                if (colors.isDark) Color(0x80FFFFFF) else Color(0xB3FFFFFF),
                                if (colors.isDark) Color(0x26FFFFFF) else Color(0x1F000000),
                                if (colors.isDark) Color(0x59FFFFFF) else Color(0x80FFFFFF)
                            ),
                            start = Offset.Zero,
                            end = Offset.Infinite
                        )
                    },
                    shape = shape
                )
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
