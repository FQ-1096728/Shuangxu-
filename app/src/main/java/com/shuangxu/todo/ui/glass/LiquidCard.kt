package com.shuangxu.todo.ui.glass

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.shuangxu.todo.ui.nexioui.NexioCornerShape

/**
 * 「按钮液化卡片」过渡（新建页）的几何辅助 —— 参照用户提供的播放器参考动效：
 * 一个圆角卡片从触发控件（按钮 / 迷你条）的位置与尺寸出发，沿弹簧一路放大成整页，
 * 边缘保持大圆角并在落位时有一次柔和回弹；内容在卡片长大的过程中渐显。
 *
 * 这里只提供两件事：
 * 1. [smoothStep]：GLSL 同款 Hermite 插值，用来把线性进度映射成「内容渐显 / 遮罩渐暗」；
 * 2. [liquidCardPath]：当前面板尺寸下、按进度插值四角圆角的连续曲率轮廓；
 *    卡片外层会再按弹簧进度做非等比缩放（按钮 -> 面板），
 *    所以飞行途中这些圆角会被拉成胶囊 / 椭圆形，落位后回到真实面板圆角（上角 radius+10dp、下角 0）。
 */
fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x < edge0) 0f else 1f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * 「按钮液化卡片」过渡期间主页背景的模糊系数（0..1），与卡片共用同一条进度：
 * - 展开：卡片撑开的同时背景由清晰渐糊，卡片接近就位时回到全模糊；
 * - 返回：卡片收拢的同时背景同步变清晰，卡片淡出前模糊已归零，
 *   不会出现「卡片没了、背景还糊着再突然变清晰」的脱节与跳帧。
 *
 * 放在绘制阶段（graphicsLayer 图层块）读取，不引起主页逐帧重组。
 */
fun liquidCardBackdropBlur(progress: Float): Float = smoothStep(0.05f, 0.85f, progress)

/**
 * 生成圆角矩形路径（连续曲率圆角，与主题卡片/弹层同款轮廓）。
 * 半径过大时由 [NexioCornerShape] 自动收敛成胶囊。
 */
fun liquidCardPath(
    size: Size,
    topRadius: Dp,
    bottomRadius: Dp,
    density: Density
): Path {
    if (size.width <= 0f || size.height <= 0f) return Path()
    val outline = NexioCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    ).createOutline(size, androidx.compose.ui.unit.LayoutDirection.Ltr, density)
    return when (outline) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }
}
