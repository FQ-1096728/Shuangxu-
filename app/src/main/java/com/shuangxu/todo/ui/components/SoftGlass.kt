package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.NexioPalette

/**
 * 小米官方（HyperOS / MiUiX）风格的扁平实色表面（v1.3.4 起事项模块换回此样式）。
 *
 * 事项卡片、设置分组、笔记卡片等内容层不再使用玻璃渐变质感，回到小米官方风格：
 * - 纯白（浅色）/ 深灰 #242424（深色）实色填充，大圆角；
 * - 无渐变、无高光、无投影、无描边，靠页面底色（#F4F4F4 / #000000）衬托层次；
 * - 高对比度模式补 1.5dp 实线描边，保证可读性。
 *
 * 真正「模糊背后真实内容」的背景模糊只保留在使用 [AppleGlassSurface] 的浮动功能层上
 * （底部导航胶囊、添加圆钮、搜索胶囊等）。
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
 * 给任意容器套上小米官方扁平实色表面。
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
    val highContrast = LocalHighContrast.current

    val fill = when (tier) {
        GlassTier.Thin, GlassTier.Regular, GlassTier.Chrome -> colors.miCard
        GlassTier.Panel -> colors.glassPanel
        GlassTier.Thick -> colors.glassTopBar
        GlassTier.Sheet -> colors.glassSheet
    }
    val solidFill = if (highContrast) {
        if (colors.isDark) NexioPalette.GlassHighContrastDark else Color.White
    } else {
        fill
    }

    var m = this
        .clip(shape)
        .background(solidFill, shape)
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
 * 小米官方风格实色卡片容器：事项卡片、设置分组、日历面板等。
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
    val shape = NexioCornerShape(radius)
    Box(
        modifier = modifier.softGlass(shape = shape, tier = tier, glowEnabled = glowEnabled),
        content = content
    )
}
