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
 * 小米官方（HyperOS）风格组件表面：实色大圆角卡片 + 极淡描边 + 轻投影。
 *
 * 设计原则（v1.2.1 起替代柔光玻璃）：
 * - 卡片、面板、导航胶囊全部使用实色填充：浅色纯白、深色深灰，层次靠底色差与轻投影；
 * - 不做镜面高光、渐变描边、顶部亮线，保持小米系统的干净实色观感；
 * - 「卡片阴影」滑杆（0.6–1.6）只缩放投影深度与描边浓度，不改任何尺寸；
 * - 降低透明度 / 高对比度下自动转为完全不透明与明确描边。
 */
enum class GlassTier(val elevation: Dp) {
    /** 2dp 级：排序胶囊等小控件 */
    Thin(2.dp),
    /** 3dp 级：事项卡片、设置分组 */
    Regular(3.dp),
    /** 4dp 级：日历面板、空状态 */
    Panel(4.dp),
    /** 4dp 级：顶部通栏（现已改为无边框透明，保留枚举兼容） */
    Thick(4.dp),
    /** 6dp 级：导航胶囊、添加圆钮、设置页 */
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
 * 给任意容器套上小米风格实色表面。
 * 通过 Modifier 而不是固定容器，非 Box 结构也能直接复用同一套材质。
 */
@Composable
fun Modifier.softGlass(
    shape: Shape,
    tier: GlassTier = GlassTier.Regular,
    glowEnabled: Boolean = true,
    showBorder: Boolean = true
): Modifier {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val scale = LocalGlassScale.current

    val fill = when (tier) {
        GlassTier.Thin, GlassTier.Regular -> colors.glassCard
        GlassTier.Panel -> colors.glassPanel
        GlassTier.Thick -> colors.glassTopBar
        GlassTier.Chrome -> colors.glassChrome
        GlassTier.Sheet -> colors.glassSheet
    }
    val solidFill = when {
        highContrast -> if (colors.isDark) Color(0xFF141416) else Color.White
        reduceTransparency -> fill.copy(alpha = 1f)
        else -> fill
    }

    var m = this
    if (glowEnabled && !highContrast && solidFill.alpha > 0f) {
        m = m.shadow(
            elevation = shadowElevation(tier.elevation, scale),
            shape = shape,
            clip = false,
            ambientColor = colors.glassShadow,
            spotColor = colors.glassShadow
        )
    }
    m = m.clip(shape).background(solidFill, shape)
    if (showBorder) {
        val borderColor = when {
            highContrast -> if (colors.isDark) Color.White else Color.Black
            reduceTransparency -> colors.glassBorder
            else -> colors.glassBorder.copy(
                alpha = (colors.glassBorder.alpha * glassGain(scale)).coerceIn(0f, 1f)
            )
        }
        m = m.border(if (highContrast) 1.5.dp else 1.dp, borderColor, shape)
    }
    return m
}

/**
 * 小米风格卡片容器：事项卡片、设置分组、日历面板等。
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
