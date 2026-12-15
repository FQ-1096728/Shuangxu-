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
 * Nexio / HyperOS 4 风格组件表面：扁平实色大圆角卡片。
 *
 * 设计原则（v1.3.0 起，参考 Nexio 课程表的 NexioUI Card）：
 * - 卡片不描边、不投影，靠「#F4F4F4 页面底 + #FFFFFF 卡片 / #000 底 + #242424 卡片」的明度差分层；
 * - 普通卡片不使用镜面高光与渐变；
 * - 高对比度模式补 1.5dp 实线描边，降低透明度模式强制不透明填充；
 * - 「卡片阴影」滑杆（0.6–1.6）仅在 >1 时给卡片叠一层极轻投影，默认 1 保持 Nexio 的纯扁平观感。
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
    /** 6dp 级：导航胶囊、设置页容器 */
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
 * 给任意容器套上 Nexio 扁平实色表面。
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

    val fill = when (tier) {
        GlassTier.Thin, GlassTier.Regular -> colors.glassCard
        GlassTier.Panel -> colors.glassPanel
        GlassTier.Thick -> colors.glassTopBar
        // 容器层（宽屏侧栏等）在 Nexio 里就是普通卡片，不再用页面底色
        GlassTier.Chrome -> colors.glassCard
        GlassTier.Sheet -> colors.glassSheet
    }
    val solidFill = when {
        highContrast -> if (colors.isDark) Color(0xFF141416) else Color.White
        reduceTransparency -> fill.copy(alpha = 1f)
        else -> fill
    }

    var m = this
    // Nexio 卡片默认纯扁平；只有把「卡片阴影」拉过 100% 才叠一层轻投影
    if (glowEnabled && !highContrast && scale > 1.001f && solidFill.alpha > 0f) {
        m = m.shadow(
            elevation = shadowElevation((tier.elevation.value * (scale - 1f)).dp, 1f),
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
 * Nexio 风格卡片容器：事项卡片、设置分组、日历面板等。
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
