package com.shuangxu.todo.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 交互反馈层的 miuix 动效实现：
 * - [rememberNexioIndication]：按压 / 悬停 / 聚焦淡色覆盖，弹簧取自 miuix `MiuixIndication`
 *   （按下 0.99/0.15s、松手 0.99/0.30s，悬停 1.0/0.6s 进入、0.96/0.2s 离开），
 *   按压 / 悬停透明度增量对齐 miuix（浅色黑 20/255、深色白 36/255 等）；
 * - [rememberNexioPressScale]：按压缩放统一使用 miuix `GlassMotion.pressDown / pressUp`；
 * - [animateNexioColor]：状态颜色统一走 miuix `GlassMotion.navContent` 的 150ms
 *   `CubicBezierEasing(0.33, 0, 0.67, 1)`。
 */
private class NexioIndicationNodeFactory(
    private val pressColor: Color,
    private val hoverColor: Color,
    private val focusColor: Color,
    private val reduceMotion: Boolean
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        NexioIndicationNode(interactionSource, pressColor, hoverColor, focusColor, reduceMotion)

    override fun equals(other: Any?): Boolean = other is NexioIndicationNodeFactory &&
        other.pressColor == pressColor &&
        other.hoverColor == hoverColor &&
        other.focusColor == focusColor &&
        other.reduceMotion == reduceMotion

    override fun hashCode(): Int {
        var result = pressColor.hashCode()
        result = 31 * result + hoverColor.hashCode()
        result = 31 * result + focusColor.hashCode()
        result = 31 * result + reduceMotion.hashCode()
        return result
    }
}

private class NexioIndicationNode(
    private val interactionSource: InteractionSource,
    private val pressColor: Color,
    private val hoverColor: Color,
    private val focusColor: Color,
    private val reduceMotion: Boolean
) : Modifier.Node(), DrawModifierNode {
    private val progress = Animatable(0f)
    private var glowColor = hoverColor
    private var pressed = false
    private var hovered = false
    private var focused = false
    private var animJob: Job? = null

    // miuix MiuixIndication：按下 / 松手与悬停各有独立弹簧
    private val pressEnterSpring: SpringSpec<Float> = MiuixMotion.pressDown()
    private val pressExitSpring: SpringSpec<Float> = MiuixMotion.pressUp()
    private val hoverEnterSpring: SpringSpec<Float> = folmeSpring(damping = 1.0f, response = 0.6f)
    private val hoverExitSpring: SpringSpec<Float> = folmeSpring(damping = 0.96f, response = 0.2f)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressed = true
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
                    is HoverInteraction.Enter -> hovered = true
                    is HoverInteraction.Exit -> hovered = false
                    is FocusInteraction.Focus -> focused = true
                    is FocusInteraction.Unfocus -> focused = false
                    else -> return@collect
                }
                refresh()
            }
        }
    }

    private fun refresh() {
        val target = when {
            pressed -> 1f
            focused -> 0.7f
            hovered -> 0.55f
            else -> 0f
        }
        if (target > 0f) {
            glowColor = when {
                pressed -> pressColor
                focused -> focusColor
                else -> hoverColor
            }
        }
        val spring: SpringSpec<Float> = when {
            pressed -> pressEnterSpring
            focused || hovered -> hoverEnterSpring
            else -> hoverExitSpring
        }
        animJob?.cancel()
        animJob = coroutineScope.launch {
            progress.animateTo(
                targetValue = target,
                animationSpec = if (reduceMotion) snap() else spring
            ) {
                this@NexioIndicationNode.invalidateDraw()
            }
            this@NexioIndicationNode.invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val t = progress.value
        if (t > 0.002f) {
            drawRect(glowColor.copy(alpha = glowColor.alpha * t))
        }
    }
}

@Composable
fun rememberNexioIndication(): Indication {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    return remember(colors, reduceMotion) {
        NexioIndicationNodeFactory(
            pressColor = if (colors.isDark) Color.White.copy(alpha = 36f / 255f) else Color.Black.copy(alpha = 20f / 255f),
            hoverColor = if (colors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f),
            focusColor = colors.accent.copy(alpha = 0.10f),
            reduceMotion = reduceMotion
        )
    }
}

/**
 * 统一的按压缩放：按下走 miuix `GlassMotion.pressDown`（0.99 / 0.15s），
 * 松手走 `pressUp`（0.99 / 0.30s）回弹；减弱动态时瞬时切换。
 * 只写 graphicsLayer 的 scale，不触发重新布局。
 */
@Composable
fun rememberNexioPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f,
    enabled: Boolean = true
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    return animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = when {
            reduceMotion -> snap()
            enabled && pressed -> MiuixMotion.pressDown()
            else -> MiuixMotion.pressUp()
        },
        label = "miuix-press-scale"
    ).value
}

/**
 * 统一的颜色过渡（选中态、完成态、禁用态等）：
 * 默认走 miuix `GlassMotion.navContent` 的 150ms 曲线；减弱动态时直接切到目标色。
 */
@Composable
fun animateNexioColor(
    targetValue: Color,
    durationMillis: Int = 150
): State<Color> {
    val reduceMotion = LocalReduceMotion.current
    return animateColorAsState(
        targetValue = targetValue,
        animationSpec = if (reduceMotion) snap()
        else tween(durationMillis = durationMillis, easing = MiuixMotion.NavContentEasing),
        label = "miuix-color"
    )
}
