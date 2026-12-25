package com.shuangxu.todo.ui.nexioui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * HyperOS / NexioUI 的**连续曲率圆角**（G2 squircle）。
 *
 * 普通圆弧圆角在直线与圆弧交界处曲率突变，看起来「接缝」明显；
 * 连续曲率圆角把过渡拉长、用三次贝塞尔从更靠近角点的位置切入，
 * 角部更饱满顺滑（NexioUI `Card` / `Button` / 背景层默认用的就是这种 G2 圆角）。
 *
 * - 四角半径自动收敛到短边的一半；半径达到短边一半（胶囊）时退化为圆弧近似；
 * - 只覆盖底色 / 裁切 / 描边的轮廓，不改变控件任何布局尺寸。
 */
class NexioCornerShape(
    private val topStart: Dp,
    private val topEnd: Dp,
    private val bottomEnd: Dp,
    private val bottomStart: Dp
) : Shape {
    constructor(radius: Dp) : this(radius, radius, radius, radius)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return Outline.Rectangle(Rect(0f, 0f, w, h))
        val limit = min(w, h) / 2f
        val tl = with(density) { topStart.toPx() }.coerceIn(0f, limit)
        val tr = with(density) { topEnd.toPx() }.coerceIn(0f, limit)
        val br = with(density) { bottomEnd.toPx() }.coerceIn(0f, limit)
        val bl = with(density) { bottomStart.toPx() }.coerceIn(0f, limit)
        if (tl + tr + br + bl <= 0f) return Outline.Rectangle(Rect(0f, 0f, w, h))

        // 胶囊（半径 = 短边一半）用圆的标准贝塞尔近似；其余用更饱满的连续曲率手柄
        fun handle(r: Float): Float = if (r >= limit - 0.5f) r * 0.5523f else r * 0.68f
        val ktl = handle(tl)
        val ktr = handle(tr)
        val kbr = handle(br)
        val kbl = handle(bl)

        val path = Path()
        path.moveTo(tl, 0f)
        path.lineTo(w - tr, 0f)
        if (tr > 0f) path.cubicTo(w - tr + ktr, 0f, w, tr - ktr, w, tr)
        path.lineTo(w, h - br)
        if (br > 0f) path.cubicTo(w, h - br + kbr, w - br + kbr, h, w - br, h)
        path.lineTo(bl, h)
        if (bl > 0f) path.cubicTo(bl - kbl, h, 0f, h - bl + kbl, 0f, h - bl)
        path.lineTo(0f, tl)
        if (tl > 0f) path.cubicTo(0f, tl - ktl, tl - ktl, 0f, tl, 0f)
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is NexioCornerShape &&
        other.topStart == topStart &&
        other.topEnd == topEnd &&
        other.bottomEnd == bottomEnd &&
        other.bottomStart == bottomStart

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        return result
    }
}

@Composable
fun rememberNexioShape(radius: Dp): Shape = remember(radius) { NexioCornerShape(radius) }

/** 只有上方两个角有连续曲率圆角（底部弹层的顶边）。 */
fun NexioTopCornerShape(top: Dp): Shape = NexioCornerShape(top, top, 0.dp, 0.dp)
