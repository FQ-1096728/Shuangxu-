package com.shuangxu.todo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import kotlin.math.abs
import kotlinx.coroutines.launch
import com.shuangxu.todo.ui.theme.NexioPalette

/**
 * HyperOS 风格开关：外观沿用既有 48×26dp 胶囊 + 20dp 白色 thumb，
 * 动效取自 miuix `basic/Switch.kt`：
 * - thumb 位移走 `ThumbPositionSpring = folmeSpring(damping = 0.6, response = 0.346s)`，轻微过冲；
 * - 按住时的拉伸 / 放大走 `ThumbScaleSpring = spring(0.6, 987)`；
 * - 按压缩放走 `GlassMotion.pressDown / pressUp`（0.99 / 0.15s、0.99 / 0.30s）；
 * - 打开时轨道用强调蓝，关闭时浅色 #E5E5E5、深色 #505050；「减弱动态」时瞬时切换。
 */
@Composable
fun NexioSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val progress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        progress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = if (reduceMotion) snap() else MiuixMotion.switchThumbPosition()
        )
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var dragging by remember { mutableStateOf(false) }
    var handledDrag by remember { mutableStateOf(false) }

    // 按压 / 拖拽时整体略缩，thumb 按进度拉伸
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && (pressed || dragging)) 0.96f else 1f,
        animationSpec = if (enabled && (pressed || dragging)) MiuixMotion.pressDown() else MiuixMotion.pressUp(),
        label = "miuix-switch-press"
    )
    val stretch by animateFloatAsState(
        targetValue = if (enabled && (pressed || dragging)) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixMotion.switchThumbScale(),
        label = "miuix-switch-stretch"
    )

    val offTrack = if (colors.isDark) NexioPalette.SwitchTrackOffDark else NexioPalette.SwitchTrackOffLight
    val trackColor = when {
        !enabled && checked -> colors.accent.copy(alpha = 0.3f)
        !enabled -> offTrack.copy(alpha = 0.5f)
        else -> lerp(offTrack, colors.accent, progress.value.coerceIn(0f, 1f))
    }

    // thumb 几何：3dp 起始，行程 22dp；拉伸时宽度 20dp → 26dp，向两侧对称长出并收敛在轨道内
    val travel = with(density) { 22.dp.toPx() }
    val stretchPx = stretch * with(density) { 6.dp.toPx() }
    val thumbWidthPx = with(density) { 20.dp.toPx() } + stretchPx
    val trackWidthPx = with(density) { 48.dp.toPx() }
    val thumbLeftPx = (with(density) { 3.dp.toPx() } + travel * progress.value - stretchPx / 2f)
        .coerceIn(0f, (trackWidthPx - thumbWidthPx).coerceAtLeast(0f))

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 26.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(NexioCapsuleShape)
            .background(trackColor)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var tracker: VelocityTracker? = null
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        handledDrag = false
                        tracker = VelocityTracker()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        handledDrag = true
                        tracker?.addPosition(change.uptimeMillis, change.position)
                        val next = (progress.value + dragAmount / travel).coerceIn(0f, 1f)
                        scope.launch { progress.snapTo(next) }
                    },
                    onDragEnd = {
                        val velocity = tracker?.calculateVelocity()?.x ?: 0f
                        tracker = null
                        dragging = false
                        val target = when {
                            abs(velocity) > 320f -> velocity > 0f
                            else -> progress.value > 0.5f
                        }
                        scope.launch {
                            progress.animateTo(
                                targetValue = if (target) 1f else 0f,
                                animationSpec = if (reduceMotion) snap() else MiuixMotion.switchThumbPosition()
                            )
                        }
                        if (handledDrag) onCheckedChange(target)
                    },
                    onDragCancel = {
                        tracker = null
                        dragging = false
                        scope.launch {
                            progress.animateTo(
                                targetValue = if (checked) 1f else 0f,
                                animationSpec = if (reduceMotion) snap() else MiuixMotion.switchThumbPosition()
                            )
                        }
                    }
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(thumbLeftPx.toInt(), 0) }
                .size(width = with(density) { thumbWidthPx.toDp() }, height = 20.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = NexioCapsuleShape,
                    clip = false,
                    ambientColor = NexioPalette.SwitchShadow,
                    spotColor = NexioPalette.SwitchShadow
                )
                .clip(NexioCapsuleShape)
                .background(Color.White)
        )
    }
}

/**
 * NexioUI 滑杆配色：强调蓝已走轨道 + 6% / 10% 中性底轨 + 白色 thumb。
 * 轨道仍用 Material3 Slider 本体，只统一颜色口径。
 */
@Composable
fun nexioSliderColors(): SliderColors {
    val colors = LocalShuangxuColors.current
    return SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = colors.accent,
        activeTickColor = Color.Transparent,
        inactiveTrackColor = colors.glassTrack,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = Color.White.copy(alpha = 0.8f),
        disabledActiveTrackColor = colors.accent.copy(alpha = 0.3f),
        disabledInactiveTrackColor = colors.glassTrack.copy(alpha = 0.6f)
    )
}
