package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import kotlinx.coroutines.launch

/**
 * miuix 风格的锚定弹出菜单（替代 Material3 `DropdownMenu` 的通用缩放 / 淡出动效）。
 *
 * 动效直接对齐 miuix `ListPopupLayout` + `ListPopupContentImpl`：
 * - 几何进度用 `FractionAnimationSpec`（spring 0.82 / 362.5，阈值 0.001）；
 * - 缩放 `0.15 → 1`，锚点在右上角（`TransformOrigin(1f, 0f)`），从触发控件下方左侧展开；
 * - 内容透明度 200ms 线性淡入、150ms 线性淡出；退场以透明度为主时序，淡出结束即卸载；
 * - 16dp 连续圆角面板（对应 miuix ListPopup 默认 `cornerRadius = 16.dp`）。
 * 定位按 miuix 列表弹层习惯：优先贴在锚点下方并与右缘对齐，下方放不下时改到上方。
 */
@Composable
fun NexioPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalShuangxuColors.current.surfaceStrong,
    cornerRadius: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val shape = rememberNexioShape(cornerRadius)

    var mounted by remember { mutableStateOf(expanded) }
    val fraction = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(expanded) {
        if (expanded) {
            mounted = true
            if (reduceMotion) {
                fraction.snapTo(1f)
                alpha.snapTo(1f)
            } else {
                launch { fraction.animateTo(1f, MiuixPopupMotion.fraction) }
                alpha.animateTo(1f, MiuixPopupMotion.alphaIn)
            }
        } else if (mounted) {
            if (reduceMotion) {
                fraction.snapTo(0f)
                alpha.snapTo(0f)
                mounted = false
            } else {
                launch { fraction.animateTo(0f, MiuixPopupMotion.fraction) }
                alpha.animateTo(0f, MiuixPopupMotion.alphaOut)
                mounted = false
            }
        }
    }

    if (!mounted) return

    val gapPx = with(density) { 4.dp.roundToPx() }
    val marginPx = with(density) { 8.dp.roundToPx() }
    val positionProvider = remember(gapPx, marginPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                val preferredX = anchorBounds.right - popupContentSize.width
                val x = preferredX.coerceIn(marginPx, maxX)
                val below = anchorBounds.bottom + gapPx
                val above = anchorBounds.top - popupContentSize.height - gapPx
                val fitsBelow = below + popupContentSize.height <= windowSize.height - marginPx
                val y = if (fitsBelow) below else above.coerceAtLeast(marginPx)
                return IntOffset(x, y)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = modifier
                .graphicsLayer {
                    val f = fraction.value
                    val s = MiuixPopupMotion.scale(f)
                    scaleX = s
                    scaleY = s
                    this.alpha = alpha.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(1f, 0f)
                }
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.16f)
                )
                .clip(shape)
                .background(containerColor, shape)
                .padding(vertical = 4.dp),
            content = content
        )
    }
}
