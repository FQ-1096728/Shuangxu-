package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.shuangxu.todo.ui.theme.LocalGlassEnabled
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 页面背景：
 * - 柔光玻璃关闭时：只铺纯色底（Nexio 风格，保持 #F4F4F4 / #000000）；
 * - 柔光玻璃开启时：纯色底上再叠一层柔和彩色光场，模拟「壁纸被磨砂玻璃透出」的观感。
 *
 * 光场全部用径向渐变为 0 的色斑绘制，不做逐帧动画与真实背景模糊，耗电和低端机表现可控；
 * 卡片、导航等表面的半透明填充与描边在 [softGlass] / [AppleGlassSurface] 里完成。
 */
@Composable
fun Modifier.glassPageBackdrop(base: Color): Modifier {
    val glass = LocalGlassEnabled.current
    val colors = LocalShuangxuColors.current
    if (!glass) return this.background(base)

    return this
        .background(base)
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind
            val unit = maxOf(w, h)

            fun blob(color: Color, cx: Float, cy: Float, radiusFraction: Float, alpha: Float) {
                val center = Offset(cx * w, cy * h)
                val radius = radiusFraction * unit
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to color.copy(alpha = alpha),
                            0.45f to color.copy(alpha = alpha * 0.55f),
                            1f to color.copy(alpha = 0f)
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            if (colors.isDark) {
                // 深色底上压低亮度，避免玻璃卡片发亮抢文字
                blob(Color(0xFF2F5FB8), 0.08f, 0.10f, 0.78f, 0.50f)
                blob(Color(0xFF6B44C4), 0.96f, 0.22f, 0.68f, 0.36f)
                blob(Color(0xFF1F9E8A), 0.12f, 0.88f, 0.74f, 0.30f)
                blob(Color(0xFFC0663C), 0.92f, 0.84f, 0.62f, 0.22f)
            } else {
                blob(Color(0xFF8FB8FF), 0.06f, 0.08f, 0.82f, 0.62f)
                blob(Color(0xFFC9A8FF), 0.98f, 0.20f, 0.68f, 0.46f)
                blob(Color(0xFF9DEBD5), 0.10f, 0.90f, 0.76f, 0.48f)
                blob(Color(0xFFFFCBA8), 0.94f, 0.84f, 0.64f, 0.42f)
            }
        }
}
