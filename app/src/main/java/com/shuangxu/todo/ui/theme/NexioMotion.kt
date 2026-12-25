package com.shuangxu.todo.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
 * Nexio 动效语汇（v1.4.0 视觉与动画重做）。
 *
 * 参考 NexioSchedule（NexioUI / HyperOS）的动效特征：
 * - 按压反馈不是 M3 水波纹，而是**整块淡色覆盖**（[rememberNexioIndication]）；
 * - 状态切换统一用高阻尼弹簧，避免生硬的线性切换；
 * - 所有时长/曲线集中在这里，界面各处口径一致，也方便「减弱动态效果」统一降级。
 */
object NexioMotion {
    /** 标准状态切换：轻微回弹 */
    val springStandard: SpringSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 520f)

    /** 轻盈落位：无回弹 */
    val springGentle: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 420f)

    /** 快速跟手：按压缩放、小控件 */
    val springSnappy: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 900f)

    /** 选中强调：略微过冲后收回 */
    val springEmphasized: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 540f)

    val tweenFast: TweenSpec<Float> = tween(durationMillis = 140, easing = FastOutSlowInEasing)
    val tweenMedium: TweenSpec<Float> = tween(durationMillis = 220, easing = FastOutSlowInEasing)
    val tweenSlow: TweenSpec<Float> = tween(durationMillis = 320, easing = FastOutSlowInEasing)
}

/**
 * NexioUI OobeEasings 的常用几条缓出曲线（文档 15.3）。
 * 用于入场 / 展开这类「从快到慢」的过渡，和弹簧搭配出 HyperOS 的节奏。
 */
object NexioEasing {
    val CubicOut = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
    val QuartOut = CubicBezierEasing(0.165f, 0.84f, 0.44f, 1f)
    val FifthOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val SineOut = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)
    val Overshoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
}

/**
 * Nexio 按压指示（Modifier.Node 实现，替代旧版 IndicationInstance）：
 * 整块淡色覆盖在控件范围内，不使用 M3 水波纹扩散。
 *
 * - 按压：一层低透明度中性色（浅色 7% 黑 / 深色 10% 白）；
 * - 悬停（鼠标 / 触控笔）：更淡的一层（55% 强度）；
 * - 聚焦（键盘导航）：强调色淡染，帮助定位；
 * - 透明度的进出走短 tween；系统开启「减弱动态效果」时直接切换。
 *
 * 圆角由调用方的 `clip(shape)` 负责裁剪，因此圆角卡片、胶囊内也能得到一致的覆盖形状。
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
        animJob?.cancel()
        animJob = coroutineScope.launch {
            progress.animateTo(
                targetValue = target,
                animationSpec = if (reduceMotion) snap()
                else tween(durationMillis = if (target > 0f) 90 else 160, easing = FastOutSlowInEasing)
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
            pressColor = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f),
            hoverColor = if (colors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
            focusColor = colors.accent.copy(alpha = 0.12f),
            reduceMotion = reduceMotion
        )
    }
}

/**
 * 统一的按压缩放：按下时缩小到 [pressedScale]，松手弹回。
 * 只写 graphicsLayer 的 scale，不触发重新布局；减弱动态时瞬时切换。
 */
@Composable
fun rememberNexioPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    return animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nexio-press-scale"
    ).value
}

/**
 * 统一的颜色过渡（选中态、完成态、禁用态等）。
 * 减弱动态时直接切到目标色，避免状态闪烁。
 */
@Composable
fun animateNexioColor(
    targetValue: Color,
    durationMillis: Int = 180
): State<Color> {
    val reduceMotion = LocalReduceMotion.current
    return animateColorAsState(
        targetValue = targetValue,
        animationSpec = if (reduceMotion) snap()
        else tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "nexio-color"
    )
}
