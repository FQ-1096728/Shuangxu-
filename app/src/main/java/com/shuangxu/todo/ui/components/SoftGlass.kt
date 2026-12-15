package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * 柔光玻璃（Soft Glass）材质：四档厚度 + 可调浓度。
 *
 * 设计原则（详见 design/soft-glass-ui/design-system.html）：
 * - 界面底色是纯色，玻璃自身保持中性，浅色近白、深色近灰，靠描边与投影分层次；
 * - 每块玻璃只有一个表面：填充 + 顶部镜面光 + 1dp 顶缘高光 + 镜面描边画在一起，不叠第二层；
 * - 厚度滑杆（0.6–1.6）只缩放填充、描边、投影的浓度，不改任何尺寸；
 * - 降低透明度 / 高对比度下自动转为更实、更可辨的填充与明确描边。
 */
enum class GlassTier(val elevation: Dp) {
    /** 12dp 级：排序胶囊等小控件 */
    Thin(4.dp),
    /** 20dp 级：事项卡片、设置分组 */
    Regular(10.dp),
    /** 20dp 级面板：日历面板、空状态 */
    Panel(12.dp),
    /** 30dp 级：顶部通栏 */
    Thick(8.dp),
    /** 36dp 级：导航胶囊、添加圆钮、设置页 */
    Chrome(14.dp),
    /** 36dp 级：底部弹层 */
    Sheet(18.dp)
}

/** 厚度增益：0.6 → 0.88，1.0 → 1.0，1.6 → 1.18 */
internal fun glassGain(scale: Float): Float = 0.7f + 0.3f * scale.coerceIn(0.6f, 1.6f)

/** 按玻璃厚度缩放透明度（只动 alpha，不动色相） */
internal fun Color.thickened(scale: Float): Color =
    copy(alpha = (alpha * glassGain(scale)).coerceIn(0f, 1f))

/**
 * 给任意容器套上柔光玻璃表面。
 * 通过 Modifier 而不是固定容器，顶部通栏、圆钮这类非 Box 结构也能直接复用同一套材质。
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

    val rawFill = when (tier) {
        GlassTier.Thin, GlassTier.Regular -> colors.glassCard
        GlassTier.Panel -> colors.glassPanel
        GlassTier.Thick -> colors.glassTopBar
        GlassTier.Chrome -> colors.glassChrome
        GlassTier.Sheet -> colors.glassSheet
    }
    val fill = when {
        highContrast -> if (colors.isDark) Color(0xFF14161F) else Color.White
        reduceTransparency -> rawFill.copy(
            alpha = rawFill.alpha.coerceAtLeast(if (colors.isDark) 0.94f else 0.96f)
        )
        else -> rawFill.thickened(scale)
    }
    val elevation = (tier.elevation.value * (0.75f + 0.25f * scale.coerceIn(0.6f, 1.6f))).dp
    val edgeLight = if (colors.isDark) Color(0x40FFFFFF) else Color(0xE6FFFFFF)
    val edgeDim = if (colors.isDark) Color(0x26FFFFFF) else Color(0x99FFFFFF)
    val borderBrush = if (highContrast) {
        val edge = if (colors.isDark) Color.White else Color.Black
        Brush.linearGradient(listOf(edge, edge))
    } else {
        Brush.linearGradient(
            colors = listOf(
                edgeLight.thickened(scale),
                colors.glassBorder.thickened(scale),
                edgeDim.thickened(scale)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }

    var m = this
    if (glowEnabled && !highContrast) {
        m = m.shadow(elevation, shape, ambientColor = colors.glassShadow, spotColor = colors.glassShadow)
    }
    m = m.clip(shape).background(fill, shape)
    if (!highContrast && !reduceTransparency) {
        m = m.drawBehind {
            // 顶部柔和镜面光：只铺上半段并向下淡出
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to colors.glassSpecular.thickened(scale),
                        0.55f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height
                ),
                size = size
            )
            // 顶缘 1dp 高光线：一条细亮线勾出表面
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, colors.glassHighlight.thickened(scale), Color.Transparent)
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, 1.dp.toPx())
            )
        }
    }
    if (showBorder) {
        m = m.border(if (highContrast) 1.5.dp else 1.dp, borderBrush, shape)
    }
    return m
}

/**
 * 柔光玻璃面板容器：事项卡片、设置分组、日历面板等。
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
