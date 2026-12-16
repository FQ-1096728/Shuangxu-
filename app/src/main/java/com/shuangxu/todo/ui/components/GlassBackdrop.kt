package com.shuangxu.todo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 背景模糊（backdrop blur）通道——HyperOS / iOS 那种「玻璃后面是真的内容」的实现。
 *
 * 思路和 Haze 一致，只是砍到只剩一层：
 * 1. 页面内容（列表等）画进一个 [GraphicsLayer]（通过 [backdropSource]），同时照常显示；
 * 2. 浮在内容之上的玻璃控件（底部导航胶囊、添加圆钮等）在自身范围内把这一层按坐标平移后
 *    重新绘制，并用 [Modifier.blur] 对绘制结果做实时高斯模糊，再叠玻璃的半透明填充与高光。
 *
 * 这样玻璃里透出的就是它正下方真实滚动的内容（被模糊了），而不是壁纸颜色或纯色底：
 * 内容滚动时列表重绘会递增 [BackdropState.drawCount]，玻璃层读这个计数从而跟着重绘。
 *
 * 注意：
 * - 玻璃控件本身必须放在 [backdropSource] 的兄弟节点上（不能放在源内容里面），
 *   否则录制源内容时玻璃又去读正在录制的图层，会拿到上一帧甚至重入；
 * - 模糊用的是 [Modifier.blur]（内部走 graphicsLayer.renderEffect，自动处理离屏合成），
 *   只有 Android 12（API 31）以上才真正生效，低版本由调用方退回半透明填充；
 * - 系统「降低透明度 / 高对比度」开启时也不做模糊，保证可读性。
 */
@Stable
class BackdropState internal constructor(internal val layer: GraphicsLayer) {
    /** 源内容每重绘一帧 +1；玻璃层在绘制时读取它，列表滚动时模糊层才会跟着刷新 */
    internal var drawCount by mutableIntStateOf(0)

    /** 源内容节点在根坐标系中的位置（px），用来把玻璃的屏幕位置换算成图层内偏移 */
    internal var originInRoot by mutableStateOf(IntOffset.Zero)

    /** 是否已经录制过至少一帧内容；没内容时玻璃只画自身填充，不去绘制空白图层 */
    internal var hasContent = false
}

/** 当前页面提供的内容源；玻璃控件通过它拿到被模糊的背景。默认 null＝不做背景模糊 */
val LocalBackdropState = compositionLocalOf<BackdropState?> { null }

@Composable
fun rememberBackdropState(): BackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { BackdropState(layer) }
}

/**
 * 把该节点绘制的内容录进 [state] 作为玻璃的背景源，同时原样显示在屏幕上。
 * 只应包住「会出现在玻璃后面的内容」，不要把玻璃控件本身包进来。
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
 * 实现分两步（顺序不能反）：
 * 1. [blur]：对本节点的绘制结果做高斯模糊，内部会建离屏层并挂 RenderEffect，
 *    这是 Compose 标准路径（与直接给离屏 GraphicsLayer 塞 BlurEffect 不同，
 *    后者没有离屏合成策略时在很多机型上直接不生效，表现为「调半径毫无变化」）；
 * 2. [drawBehind]：把源内容图层按玻璃在屏幕上的位置平移过来，作为本节点唯一绘制内容。
 *
 * @param glassPos 玻璃控件在根坐标系中的位置（px）
 * @param blurRadius 模糊半径，越大背后内容越糊、越只剩色团
 */
fun Modifier.backdropBlur(
    state: BackdropState,
    glassPos: IntOffset,
    blurRadius: Dp
): Modifier = this
    .blur(radius = blurRadius)
    .drawBehind {
        // 读取重绘计数：源列表滚动重绘后，这里会被重新执行，模糊背景跟着更新
        @Suppress("UNUSED_VARIABLE")
        val revision = state.drawCount
        if (!state.hasContent) return@drawBehind

        val dx = (glassPos.x - state.originInRoot.x).toFloat()
        val dy = (glassPos.y - state.originInRoot.y).toFloat()
        translate(left = -dx, top = -dy) {
            drawLayer(state.layer)
        }
    }

/** 玻璃位置换算用：取整的根坐标 */
internal fun Offset.toIntOffset(): IntOffset =
    IntOffset(x.roundToInt(), y.roundToInt())
