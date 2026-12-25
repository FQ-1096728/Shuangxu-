package com.shuangxu.todo.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import kotlin.math.roundToInt

/**
 * 实时背景采样状态（柔光玻璃的「底」）。
 *
 * 思路与参考项目 NexioSchedule 的 backdrop 通道一致，但只保留一层：
 * 1. 滚动内容（列表所在页面）通过 [backdropSource] 画进一个 [GraphicsLayer]，同时照常显示；
 * 2. 浮在内容之上的玻璃控件（底部导航胶囊、顶栏）在自身范围内把这一层按坐标平移后重画，
 *    用 [Modifier.blur]（内部走 RenderEffect，Android 12+ 生效）实时高斯模糊，
 *    再叠上半透明填充、内发光、细磨砂与描边。
 *
 * 两层之间靠 [drawCount] 联动：源内容每次重绘都会 +1，玻璃绘制期读取它，
 * 于是列表滚动时模糊层跟着逐帧刷新，而不是停在一张旧图上。
 *
 * 玻璃控件必须是 [backdropSource] 的兄弟节点，不能包进源里，否则会录到自己。
 */
@Stable
class BackdropState internal constructor(internal val layer: GraphicsLayer) {
    /** 源内容每重绘一帧 +1；玻璃层绘制期读取，用于订阅刷新 */
    internal var drawCount by mutableIntStateOf(0)

    /** 源内容节点在根坐标系中的位置（px），用来把玻璃的屏幕位置换算成图层内偏移 */
    internal var originInRoot by mutableStateOf(IntOffset.Zero)

    /** 是否已经录过至少一帧内容 */
    internal var hasContent = false
}

@Composable
fun rememberBackdropState(): BackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { BackdropState(layer) }
}

/**
 * 把节点绘制的内容录进 [state] 作为玻璃的背景源，同时原样显示。
 * 只包住「会出现在玻璃下方的内容」；需要被模糊到的纯色底应放在其内层（链式顺序在前）。
 */
fun Modifier.backdropSource(state: BackdropState): Modifier = this
    .onGloballyPositioned { coords ->
        val pos = coords.positionInRoot()
        val origin = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
        if (state.originInRoot != origin) state.originInRoot = origin
    }
    .drawWithContent {
        val w = size.width.roundToInt().coerceAtLeast(1)
        val h = size.height.roundToInt().coerceAtLeast(1)
        state.layer.record(this, layoutDirection, IntSize(w, h)) {
            this@drawWithContent.drawContent()
        }
        drawLayer(state.layer)
        state.hasContent = true
        state.drawCount++
    }

/**
 * 把「正下方真实内容的实时模糊」画到当前节点上。
 *
 * [Modifier.blur] 必须挂在真正有绘制内容的节点上：它给本节点建离屏层并挂 RenderEffect，
 * 随后 [drawBehind] 把源图层平移到玻璃的位置作为本节点唯一的绘制内容，整块被模糊后
 * 再由外层裁剪形状（胶囊 / 顶栏玻璃）。
 *
 * @param glassPos 玻璃节点在根坐标系中的位置（px），绘制期读取；读到状态变化会触发重绘
 * @param blurRadius 模糊半径，越大背后越只剩色团
 */
fun Modifier.backdropBlur(
    state: BackdropState,
    glassPos: () -> IntOffset,
    blurRadius: Dp
): Modifier = this
    .blur(blurRadius, BlurredEdgeTreatment.Rectangle)
    .drawBehind {
        @Suppress("UNUSED_VARIABLE")
        val revision = state.drawCount
        if (!state.hasContent) return@drawBehind
        val pos = glassPos()
        val dx = (pos.x - state.originInRoot.x).toFloat()
        val dy = (pos.y - state.originInRoot.y).toFloat()
        translate(left = -dx, top = -dy) {
            drawLayer(state.layer)
        }
    }

/**
 * 顶栏柔光玻璃浮层：整块玻璃从状态栏一直铺到顶栏（及今日页排序行）底部。
 *
 * - 底层：把下方滚动内容实时模糊后铺满，再用竖向渐变把它往下渐隐，底边和清晰内容无缝衔接
 *   （渐进模糊，越靠近顶栏越糊、越往下越清）；
 * - 面层：同色系的薄雾从上往下渐透，让内容「若隐若现」，文字与图标依旧锐利；
 * - 不可用时（Android 12 以下 / 降低透明度 / 高对比度）退回实色底，内容被玻璃挡住，与旧版一致。
 */
@Composable
fun SoftGlassTopChrome(
    backdrop: BackdropState?,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val highContrast = LocalHighContrast.current
    val reduceTransparency = LocalReduceTransparency.current
    val active = backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !reduceTransparency && !highContrast

    var posInRoot by remember { mutableStateOf(IntOffset.Zero) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val next = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                if (posInRoot != next) posInRoot = next
            }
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
            // 底：实时模糊后的内容 + 竖向渐隐（顶部全糊 → 底部完全透明）
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .backdropBlur(
                            state = backdrop!!,
                            glassPos = { posInRoot },
                            blurRadius = blurRadius
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val mask = Brush.verticalGradient(
                                0f to Color.Black,
                                0.5f to Color.Black,
                                1f to Color.Transparent
                            )
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = mask, blendMode = BlendMode.DstIn)
                            }
                        }
                )
            }
            // 面：薄雾（浅色近白 / 深色近黑），随高度渐透，内容若隐若现
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val top = if (colors.isDark) Color(0xFF0C0C0E).copy(alpha = 0.84f)
                        else Color(0xFFF4F4F4).copy(alpha = 0.78f)
                        val veil = Brush.verticalGradient(
                            0f to top,
                            0.52f to top.copy(alpha = top.alpha * 0.55f),
                            1f to Color.Transparent
                        )
                        onDrawBehind { drawRect(brush = veil) }
                    }
            )
        } else {
            Box(modifier = Modifier.matchParentSize().background(colors.background))
        }
        content()
    }
}
