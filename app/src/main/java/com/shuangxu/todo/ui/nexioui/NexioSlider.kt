package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.NexioPalette
import com.shuangxu.todo.ui.theme.NexioTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * NexioUI `Slider`（使用文档 8.3）的本地实现：
 * 连续 / 分段滑条，48dp 高度，6dp 胶囊轨道 + 22dp 白色 thumb；
 * 拖动跟手使用 `MiuixMotion.sliderDragging`，松手落位使用 `sliderSettling`（0.96 / 322），
 * 减弱动态时全部瞬时落位。
 */
@Composable
fun NexioSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    val settledFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (reduceMotion || dragging) snap() else MiuixMotion.sliderSettling(),
        label = "miuix-slider-settle"
    )
    val shown = if (dragging) fraction else settledFraction
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging) 1.12f else 1f,
        animationSpec = if (dragging) MiuixMotion.sliderDragging() else MiuixMotion.sliderSettling(),
        label = "miuix-slider-thumb"
    )
    val thumbRadius = 11.dp
    val trackHeight = 6.dp
    val thumbPx = with(density) { thumbRadius.toPx() }
    val trackPx = with(density) { trackHeight.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    dragging = true
                    fun update(x: Float) {
                        val usable = (size.width - thumbPx * 2).coerceAtLeast(1f)
                        val f = ((x - thumbPx) / usable).coerceIn(0f, 1f)
                        var v = valueRange.start + span * f
                        if (steps > 0) {
                            val stepSize = span / (steps + 1)
                            v = valueRange.start + ((v - valueRange.start) / stepSize).roundToInt() * stepSize
                        }
                        onValueChange(v.coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                    update(down.position.x)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        update(change.position.x)
                        change.consume()
                    }
                    dragging = false
                    onValueChangeFinished?.invoke()
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val left = thumbPx
            val right = size.width - thumbPx
            val radius = CornerRadius(trackPx / 2f, trackPx / 2f)
            drawRoundRect(
                color = colors.glassTrack,
                topLeft = Offset(left, cy - trackPx / 2f),
                size = Size((right - left).coerceAtLeast(0f), trackPx),
                cornerRadius = radius
            )
            val activeW = (right - left) * shown
            if (activeW > 0f) {
                drawRoundRect(
                    color = if (enabled) colors.accent else colors.accent.copy(alpha = 0.35f),
                    topLeft = Offset(left, cy - trackPx / 2f),
                    size = Size(activeW, trackPx),
                    cornerRadius = radius
                )
            }
        }
        val thumbCX = thumbPx + (widthPx - thumbPx * 2).coerceAtLeast(0f) * shown
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (thumbCX - thumbPx).roundToInt(),
                        y = with(density) { (24.dp - thumbRadius).toPx() }.roundToInt()
                    )
                }
                .size(thumbRadius * 2)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(
                    elevation = 3.dp,
                    shape = NexioCapsuleShape,
                    clip = false,
                    ambientColor = NexioPalette.SwitchShadow,
                    spotColor = NexioPalette.SwitchShadow
                )
                .clip(NexioCapsuleShape)
                .background(if (enabled) Color.White else Color.White.copy(alpha = 0.7f))
        )
    }
}

/**
 * NexioUI `NumberPicker`（使用文档 8.6）的本地实现：竖向滚轮，3~5 行可见，
 * 拖动跟手、松手以 `MiuixMotion.sliderSettling` 吸附到最近一项并回调。
 */
@Composable
fun NexioNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    label: (Int) -> String = { it.toString() },
    itemHeight: Dp = 44.dp,
    visibleItemCount: Int = 3
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val itemPx = with(density) { itemHeight.toPx() }
    val half = (visibleItemCount / 2).coerceAtLeast(1)
    val current = remember { Animatable(value.toFloat()) }
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (!dragging && current.value != value.toFloat()) {
            current.animateTo(
                targetValue = value.toFloat(),
                animationSpec = if (reduceMotion) snap() else MiuixMotion.default()
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .height(itemHeight * visibleItemCount)
            .pointerInput(range, reduceMotion) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (current.value - dragAmount / itemPx)
                            .coerceIn(range.first.toFloat(), range.last.toFloat())
                        scope.launch { current.snapTo(next) }
                    },
                    onDragEnd = {
                        dragging = false
                        val target = current.value.roundToInt().coerceIn(range.first, range.last)
                        scope.launch {
                            current.animateTo(
                                targetValue = target.toFloat(),
                                animationSpec = if (reduceMotion) snap() else MiuixMotion.sliderSettling()
                            )
                            if (target != value) onValueChange(target)
                        }
                    },
                    onDragCancel = {
                        dragging = false
                        val target = current.value.roundToInt().coerceIn(range.first, range.last)
                        scope.launch {
                            current.animateTo(
                                targetValue = target.toFloat(),
                                animationSpec = if (reduceMotion) snap() else MiuixMotion.sliderSettling()
                            )
                            if (target != value) onValueChange(target)
                        }
                    }
                )
            }
    ) {
        val heightPx = with(density) { maxHeight.toPx() }
        // 选中行底色带
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(itemHeight)
                .clip(NexioCapsuleShape)
                .background(colors.miCardAlt.copy(alpha = 0.55f))
        )
        val anim = current.value
        val base = anim.roundToInt()
        for (i in -half..half) {
            val idx = base + i
            if (idx !in range) continue
            val dy = (idx - anim) * itemPx
            if (kotlin.math.abs(dy) > heightPx / 2f + itemPx) continue
            val dist = (kotlin.math.abs(idx - anim) / (half + 0.4f)).coerceIn(0f, 1f)
            Text(
                text = label(idx),
                style = NexioTheme.textStyles.title3,
                color = colors.textPrimary,
                fontWeight = if (dist < 0.35f) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = dy
                        alpha = 1f - dist * 0.72f
                        val s = 1f - dist * 0.14f
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}

/** 时间滚轮：24 小时制「时 : 分」，供 ClockPickerDialog 使用（替代 Material3 TimePicker）。 */
@Composable
fun NexioTimeWheel(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioNumberPicker(
            value = hour,
            onValueChange = onHourChange,
            range = 0..23,
            label = { "%02d".format(it) },
            modifier = Modifier.weight(1f),
            itemHeight = 46.dp,
            visibleItemCount = 3
        )
        Text(
            text = ":",
            style = NexioTheme.textStyles.title2,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        NexioNumberPicker(
            value = minute,
            onValueChange = onMinuteChange,
            range = 0..59,
            label = { "%02d".format(it) },
            modifier = Modifier.weight(1f),
            itemHeight = 46.dp,
            visibleItemCount = 3
        )
    }
}
