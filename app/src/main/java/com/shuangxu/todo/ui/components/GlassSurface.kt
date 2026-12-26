package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioPalette

/**
 * 液态玻璃面板（通用）。
 * 与 AppleGlassSurface 同一套规范：玻璃无自身色相、单一表面、内高光 + 透镜描边 + 中性投影。
 * 仅用于功能层；列表、卡片等内容层请使用 MiCard。
 * surfaceColor 参数保留以兼容既有调用，材质本身不再依赖它产生色相。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    glowEnabled: Boolean = true,
    surfaceColor: Color = LocalShuangxuColors.current.surfaceGlass,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val shape = NexioCornerShape(radius)

    val base = if (colors.isDark) NexioPalette.GlassBaseDark else NexioPalette.GlassBaseLight
    val fillAlpha = when {
        highContrast -> 1f
        reduceTransparency -> if (colors.isDark) 0.94f else 0.96f
        colors.isDark -> 0.72f
        else -> 0.80f
    }
    val shadowColor = if (colors.isDark) NexioPalette.ShadowDeep else NexioPalette.ShadowSoft

    Box(
        modifier = modifier.then(
            if (glowEnabled && !highContrast) {
                Modifier.shadow(14.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
            } else Modifier
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(base.copy(alpha = fillAlpha))
                .drawBehind {
                    if (!highContrast && !reduceTransparency) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    if (colors.isDark) NexioPalette.SheenStrongDark else NexioPalette.SheenStrongLight,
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
                                if (colors.isDark) NexioPalette.HairlineStrongDark else NexioPalette.HairlineStrongLight,
                                if (colors.isDark) NexioPalette.HairlineMidDark else NexioPalette.HairlineSoftLight,
                                if (colors.isDark) NexioPalette.HairlineEdgeDark else NexioPalette.HairlineEdgeLight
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
