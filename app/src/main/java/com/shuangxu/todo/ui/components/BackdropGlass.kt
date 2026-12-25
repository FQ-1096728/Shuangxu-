package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.shuangxu.todo.ui.glass.isLiveGlassSupported
import com.shuangxu.todo.ui.glass.rememberProgressiveBlurEffects
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

private val RectShapeBlock: () -> Shape = { RectangleShape }

/**
 * 顶栏柔光玻璃浮层：与参考项目 ProgressiveBlurTopBar 同一条路径。
 *
 * 顶栏不是一整块均匀糊玻璃，而是「渐进模糊」：顶部最糊（最大半径 10.8dp），
 * 沿 Y 轴往下连续变清、底部渐隐到透明，因此标题与按钮清晰、下方滚动内容只在
 * 靠近状态栏的那一段被糊成柔和色带（与 Xiaomi COUI 原生顶栏一致）。
 *
 * 实现：`drawBackdrop` 采下整页内容，再交给 AGSL 着色器做 24 点螺旋变半径高斯 +
 * 9 点降噪，并混入 20% 表面色；不依赖 RenderEffect 模糊，Android 13+ 全量生效。
 *
 * 没有采样源 / 降低透明度 / 高对比度 / Android 12 以下时退回实色底。
 */
@Composable
fun SoftGlassTopChrome(
    backdrop: GlassBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val highContrast = LocalHighContrast.current
    val reduceTransparency = LocalReduceTransparency.current
    val active = backdrop != null &&
        isLiveGlassSupported() &&
        !reduceTransparency && !highContrast

    val tint = if (colors.isDark) Color(0xFF121214) else Color(0xFFF4F4F4)
    val effects = rememberProgressiveBlurEffects(
        key = "shuangxu_top_chrome_progressive",
        tintColor = tint
    )

    Box(
        modifier = modifier
            // 顶栏浮在内容之上：空白处的点击 / 滑动不再穿透到下面的列表卡片；
            // 子按钮（标题、设置、横幅、排序）先处理事件，已消费的不会被这里拦掉
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        event.changes.forEach { change ->
                            if (!change.isConsumed) change.consume()
                        }
                    }
                }
            }
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBackdrop(
                        backdrop = backdrop!!,
                        shape = RectShapeBlock,
                        effects = effects,
                        shadow = null,
                    )
            )
        } else {
            Box(modifier = Modifier.matchParentSize().background(colors.background))
        }
        content()
    }
}
