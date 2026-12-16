package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * HyperOS 4 / Nexio 风格的柔光玻璃表面（v1.3.3 起始终开启，删除了开关）。
 *
 * 页面底色是纯色（浅 #F4F4F4 / 深 #000000），卡片等「其他模块」的玻璃靠表面自身层次表达：
 * - 半透明竖向渐变填充（顶部更亮、底部略带冷调，卡片底下透出页面底色）；
 * - 顶部镜面高光 + 1dp 渐变发丝描边 + 按档位加深的柔和投影；
 * - 高对比度 / 降低透明度模式降级为实色表面，保证可读性。
 *
 * 真正「模糊背后内容」的背景模糊只用在使用 [AppleGlassSurface] 的浮动功能层上
 * （底部导航胶囊、添加圆钮等）；卡片位于列表流内、身后只有纯色页面底，不需要也不该做模糊。
 */
enum class GlassTier(val elevation: Dp) {
    /** 2dp 级：排序胶囊等小控件 */
    Thin(2.dp),
    /** 3dp 级：事项卡片、设置分组 */
    Regular(3.dp),
    /** 4dp 级：日历面板、空状态 */
    Panel(4.dp),
    /** 4dp 级：顶部通栏（保留枚举兼容） */
    Thick(4.dp),
    /** 6dp 级：设置页容器等 */
    Chrome(6.dp),
    /** 8dp 级：底部弹层 */
    Sheet(8.dp)
}

/** 阴影增益：0.6 → 0.70，1.0 → 1.0，1.6 → 1.18 */
internal fun glassGain(scale: Float): Float = 0.7f + 0.3f * scale.coerceIn(0.6f, 1.6f)

/** 按「卡片阴影」强度缩放投影深度 */
internal fun shadowElevation(base: Dp, scale: Float): Dp =
    (base.value * glassGain(scale)).dp

/**
 * 给任意容器套上柔光玻璃表面。
 * 通过 Modifier 而不是固定容器，非 Box 结构也能直接复用同一套材质。
 */
@Composable
fun Modifier.softGlass(
    shape: Shape,
    tier: GlassTier = GlassTier.Regular,
    glowEnabled: Boolean = true,
    showBorder: Boolean = false
): Modifier {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val scale = LocalGlassScale.current

    if (!reduceTransparency && !highContrast) {
        val alpha = when (tier) {
            GlassTier.Thin -> 0.56f
            GlassTier.Regular -> 0.68f
            GlassTier.Panel -> 0.72f
            GlassTier.Thick -> 0.68f
            GlassTier.Chrome -> 0.62f
            GlassTier.Sheet -> 0.84f
        }
        val top = if (colors.isDark) Color(0xFF3C3C40) else Color(0xFFFDFEFF)
        val bottom = if (colors.isDark) Color(0xFF202024) else Color(0xFFEEF4FF)
        val fillBrush = Brush.verticalGradient(
            listOf(
                top.copy(alpha = (alpha + 0.10f).coerceAtMost(1f)),
                bottom.copy(alpha = alpha)
            )
        )
        val sheen = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.55f),
            0.30f to Color.Transparent
        )
        val borderBrush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.26f else 0.95f),
                Color.White.copy(alpha = if (colors.isDark) 0.05f else 0.35f),
                (if (colors.isDark) Color.White else Color.Black).copy(alpha = if (colors.isDark) 0.10f else 0.07f)
            )
        )
        var m = this
        if (glowEnabled) {
            m = m.shadow(
                elevation = shadowElevation((tier.elevation.value + 3f).dp, scale),
                shape = shape,
                clip = false,
                ambientColor = colors.glassShadow,
                spotColor = colors.glassShadow
            )
        }
        return m
            .clip(shape)
            .background(fillBrush, shape)
            .background(sheen, shape)
            .border(width = if (showBorder) 1.5.dp else 1.dp, brush = borderBrush, shape = shape)
    }

    val fill = when (tier) {
        GlassTier.Thin, GlassTier.Regular -> colors.glassCard
        GlassTier.Panel -> colors.glassPanel
        GlassTier.Thick -> colors.glassTopBar
        GlassTier.Chrome -> colors.glassCard
        GlassTier.Sheet -> colors.glassSheet
    }
    val solidFill = if (highContrast) {
        if (colors.isDark) Color(0xFF141416) else Color.White
    } else {
        fill.copy(alpha = 1f)
    }

    var m = this
    if (glowEnabled && !highContrast && solidFill.alpha > 0f) {
        m = m.shadow(
            elevation = shadowElevation(tier.elevation, 1f),
            shape = shape,
            clip = false,
            ambientColor = colors.glassShadow,
            spotColor = colors.glassShadow
        )
    }
    m = m.clip(shape).background(solidFill, shape)
    if (showBorder || highContrast) {
        val borderColor = if (highContrast) {
            if (colors.isDark) Color.White else Color.Black
        } else {
            colors.glassBorder
        }
        m = m.border(if (highContrast) 1.5.dp else 1.dp, borderColor, shape)
    }
    return m
}

/**
 * 柔光玻璃卡片容器：事项卡片、设置分组、日历面板等。
 * 只替换表面材质，内部布局内容原样放入即可。
 */
@Composable
fun SoftGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    tier: GlassTier = GlassTier.Regular,
    glowEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier.softGlass(shape = shape, tier = tier, glowEnabled = glowEnabled),
        content = content
    )
}
