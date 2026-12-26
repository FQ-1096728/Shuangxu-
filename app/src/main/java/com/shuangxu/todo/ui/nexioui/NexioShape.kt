package com.shuangxu.todo.ui.nexioui

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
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

        return nexioContinuousOutline(size, tl, tr, br, bl)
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


/** 四个角的连续曲率轮廓（四角像素半径）；[NexioCornerShape] 与 [NexioThemeShape] 共用 */
private fun nexioContinuousOutline(size: Size, tl: Float, tr: Float, br: Float, bl: Float): Outline {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f || tl + tr + br + bl <= 0f) return Outline.Rectangle(Rect(0f, 0f, w, h))
    val limit = min(w, h) / 2f
    val l = tl.coerceIn(0f, limit)
    val r = tr.coerceIn(0f, limit)
    val b = br.coerceIn(0f, limit)
    val a = bl.coerceIn(0f, limit)
    // 胶囊（半径 = 短边一半）用圆的标准贝塞尔近似；其余用更饱满的连续曲率手柄
    fun handle(radius: Float): Float = if (radius >= limit - 0.5f) radius * 0.5523f else radius * 0.68f
    val ktl = handle(l)
    val ktr = handle(r)
    val kbr = handle(b)
    val kbl = handle(a)

    val path = Path()
    path.moveTo(l, 0f)
    path.lineTo(w - r, 0f)
    if (r > 0f) path.cubicTo(w - r + ktr, 0f, w, r - ktr, w, r)
    path.lineTo(w, h - b)
    if (b > 0f) path.cubicTo(w, h - b + kbr, w - b + kbr, h, w - b, h)
    path.lineTo(a, h)
    if (a > 0f) path.cubicTo(a - kbl, h, 0f, h - a + kbl, 0f, h - a)
    path.lineTo(0f, l)
    if (l > 0f) path.cubicTo(0f, l - ktl, l - ktl, 0f, l, 0f)
    path.close()
    return Outline.Generic(path)
}

/**
 * 适配 Material3 `Shapes` 的连续曲率形状（`CornerBasedShape`）。
 * 仅用于主题形状令牌；页面与组件直接使用 [NexioCornerShape]。
 */
class NexioThemeShape(private val radius: Dp) : CornerBasedShape(
    topStart = CornerSize(radius),
    topEnd = CornerSize(radius),
    bottomEnd = CornerSize(radius),
    bottomStart = CornerSize(radius)
) {
    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize
    ): CornerBasedShape = this

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection
    ): Outline = nexioContinuousOutline(size, topStart, topEnd, bottomEnd, bottomStart)
}

@Composable
fun rememberNexioShape(radius: Dp): Shape = remember(radius) { NexioCornerShape(radius) }

/** 只有上方两个角有连续曲率圆角（底部弹层的顶边）。 */
fun NexioTopCornerShape(top: Dp): Shape = NexioCornerShape(top, top, 0.dp, 0.dp)

/** 只有下方两个角有连续曲率圆角（底部操作面板的底边）。 */
fun NexioBottomCornerShape(bottom: Dp): Shape = NexioCornerShape(0.dp, 0.dp, bottom, bottom)

/** 圆形 / 胶囊轮廓：用超大半径触发 [NexioCornerShape] 的胶囊分支，替代 `CircleShape`。 */
val NexioCapsuleShape: Shape = NexioCornerShape(1000.dp)
