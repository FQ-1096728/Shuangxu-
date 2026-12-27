package com.shuangxu.todo.ui.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.util.lerp
import com.shuangxu.todo.ui.theme.MiuixLiquidCardMotion
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * 「新建按钮液化」过渡（新建页）的几何辅助：
 *
 * 整个放大 / 收回过程都不出现方形四角：
 * 1. 从触发圆钮的矩形出发，外接矩形平滑长满整张面板；这期间圆角始终取短边的一半 ——
 *    正圆 → 纵向 / 横向胶囊（跑道形），边缘只带一层中段外鼓的液滴感，没有任何直角或方角；
 * 2. 面板已经就位后（[MiuixLiquidCardMotion.GrowEnd]），才把圆角从全圆收成面板自身圆角
 *    （上角 radius+10dp、下角贴底变直），落位过冲时再带一次很轻的鼓胀回弹。
 *
 * 这里提供两件事：
 * 1. [smoothStep]：GLSL 同款 Hermite 插值，用来把线性进度映射成「内容渐显 / 遮罩渐暗」；
 * 2. [liquidMorphFrame] + [liquidMorphPath]：按进度算出每一帧的外接矩形、上下角圆角与四边鼓胀量，
 *    并拼成连续曲率轮廓。端点处鼓胀量为 0，首帧与按钮圆形重合、末帧与面板轮廓完全一致。
 */
fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x < edge0) 0f else 1f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * 「新建按钮液化」过渡期间主页背景的模糊系数（0..1），与液化进度共用同一条曲线：
 * - 展开：圆滴撑大 + 铺满面板的同时背景由清晰渐糊，面板落位时达到全模糊；
 * - 返回：面板缩回圆形的同时背景同步变清晰，圆滴淡出前模糊已归零，
 *   不会出现「卡片没了、背景还糊着再突然变清晰」的脱节与跳帧。
 *
 * 放在绘制阶段（graphicsLayer 图层块）读取，不引起主页逐帧重组。
 */
fun liquidCardBackdropBlur(progress: Float): Float =
    smoothStep(
        MiuixLiquidCardMotion.BackdropBlurStart,
        MiuixLiquidCardMotion.BackdropBlurEnd,
        progress
    )

/** 液化轮廓的当前帧几何：全部使用像素坐标。 */
data class LiquidMorphFrame(
    /** 当前外接矩形（绘制坐标系） */
    val rect: Rect,
    /** 上边两角圆角半径（px） */
    val topCorner: Float,
    /** 下边两角圆角半径（px） */
    val bottomCorner: Float,
    /** 左右两条边中段向外鼓出的峰值（px，正 = 外鼓） */
    val bulgeX: Float,
    /** 上下两条边中段向外鼓出的峰值（px，正 = 外鼓） */
    val bulgeY: Float
)

/**
 * 按进度 [progress] 求当前液化轮廓帧。
 *
 * @param anchor 触发按钮矩形（圆形按钮）
 * @param panel 最终面板矩形
 * @param panelTopCorner 面板最终上角圆角（px）
 */
fun liquidMorphFrame(
    anchor: Rect,
    panel: Rect,
    panelTopCorner: Float,
    progress: Float
): LiquidMorphFrame {
    // 长大阶段用 smoothStep 在两端自然减速；长满面板后才开始圆角收束，中途不会出现四角轮廓
    val grow = smoothStep(0f, MiuixLiquidCardMotion.GrowEnd, progress)
    val settle = smoothStep(MiuixLiquidCardMotion.CornerSettleStart, 1f, progress)

    val rect = lerpRect(anchor, panel, grow)

    // 全程最大圆角 = 短边一半：正圆 → 胶囊 / 跑道形（不是圆角方形）
    val maxRound = min(rect.width, rect.height) * 0.5f
    val topCorner = lerp(maxRound, panelTopCorner.coerceIn(0f, maxRound), settle)
    val bottomCorner = lerp(maxRound, 0f, settle)

    // 长大中段的液态鼓胀（sin 半波，两端严格为 0），只让圆滴边缘轻微起伏
    val growBulge = sin(PI.toFloat() * grow) *
        min(rect.width, rect.height) * MiuixLiquidCardMotion.GrowBulge

    // 弹簧落位过冲 → 面板四周一次很轻的鼓胀回弹；收拢到 0..1 内部时不参与
    val overshoot = ((progress - 1f) / MiuixLiquidCardMotion.SettleOvershoot).coerceIn(0f, 1f)
    val settleBulge = overshoot * min(panel.width, panel.height) * MiuixLiquidCardMotion.SettleBulge

    return LiquidMorphFrame(
        rect = rect,
        topCorner = topCorner,
        bottomCorner = bottomCorner,
        bulgeX = growBulge + settleBulge,
        bulgeY = growBulge + settleBulge
    )
}

/**
 * 把 [frame] 画成连续圆角轮廓的 [Path]：
 * 四角用三次贝塞尔逼近 1/4 圆弧（系数 0.5523，圆角半径等于半宽时恰好是正圆 / 半圆胶囊端头），
 * 四条边用控制点外推的贝塞尔曲线形成中段外鼓的弧面。
 */
fun liquidMorphPath(frame: LiquidMorphFrame): Path {
    val rect = frame.rect
    val w = rect.width
    val h = rect.height
    if (w <= 0.5f || h <= 0.5f) return Path()

    val maxRadius = min(w, h) * 0.5f
    val rTop = frame.topCorner.coerceIn(0f, maxRadius)
    val rBottom = frame.bottomCorner.coerceIn(0f, maxRadius)
    val left = rect.left
    val top = rect.top
    val right = rect.right
    val bottom = rect.bottom

    // 三次贝塞尔在 t=0.5 处只走控制点位移的 3/4，故控制点外推量 = 目标鼓出量 / 0.75
    val bowX = frame.bulgeX / 0.75f
    val bowY = frame.bulgeY / 0.75f
    val k = 0.55228475f

    val path = Path()
    path.moveTo(left + rTop, top)

    // 上边（左 → 右）：圆角已到短边一半时直边长度为 0，跳过，避免在正圆 / 胶囊端头中点顶出小尖
    val topSpan = (right - rTop) - (left + rTop)
    if (topSpan > 0.25f) {
        path.cubicTo(
            left + rTop + topSpan / 3f, top - bowY,
            right - rTop - topSpan / 3f, top - bowY,
            right - rTop, top
        )
    }
    // 右上角
    path.cubicTo(
        right - rTop + rTop * k, top,
        right, top + rTop - rTop * k,
        right, top + rTop
    )

    // 右边（上 → 下）
    val rightSpan = (bottom - rBottom) - (top + rTop)
    if (rightSpan > 0.25f) {
        path.cubicTo(
            right + bowX, top + rTop + rightSpan / 3f,
            right + bowX, bottom - rBottom - rightSpan / 3f,
            right, bottom - rBottom
        )
    }
    // 右下角
    path.cubicTo(
        right, bottom - rBottom + rBottom * k,
        right - rBottom + rBottom * k, bottom,
        right - rBottom, bottom
    )

    // 下边（右 → 左）
    val bottomSpan = (right - rBottom) - (left + rBottom)
    if (bottomSpan > 0.25f) {
        path.cubicTo(
            right - rBottom - bottomSpan / 3f, bottom + bowY,
            left + rBottom + bottomSpan / 3f, bottom + bowY,
            left + rBottom, bottom
        )
    }
    // 左下角
    path.cubicTo(
        left + rBottom - rBottom * k, bottom,
        left, bottom - rBottom + rBottom * k,
        left, bottom - rBottom
    )

    // 左边（下 → 上）
    val leftSpan = (bottom - rBottom) - (top + rTop)
    if (leftSpan > 0.25f) {
        path.cubicTo(
            left - bowX, bottom - rBottom - leftSpan / 3f,
            left - bowX, top + rTop + leftSpan / 3f,
            left, top + rTop
        )
    }
    // 左上角
    path.cubicTo(
        left, top + rTop - rTop * k,
        left + rTop - rTop * k, top,
        left + rTop, top
    )

    path.close()
    return path
}

private fun lerpRect(a: Rect, b: Rect, t: Float): Rect = Rect(
    lerp(a.left, b.left, t),
    lerp(a.top, b.top, t),
    lerp(a.right, b.right, t),
    lerp(a.bottom, b.bottom, t)
)
