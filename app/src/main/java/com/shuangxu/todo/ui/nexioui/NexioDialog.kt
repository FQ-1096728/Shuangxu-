package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * NexioUI 弹窗卡片：连续曲率大圆角 + 入场弹性缩放 / 淡入。
 * 外观与 NexioUI `OverlayDialog` 的实色面板一致（shell 由调用方放进 Dialog 里）。
 */
@Composable
fun NexioDialogCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) tween(160) else spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "nexio-dialog-enter"
    )
    val shape = rememberNexioShape(cornerRadius)
    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                scaleX = 0.9f + 0.1f * enter
                scaleY = 0.9f + 0.1f * enter
            }
            .clip(shape)
            .background(colors.sheetBackground, shape)
            .padding(padding),
        content = content
    )
}

/** 底部面板统一入场进度：由下往上滑入 + 淡入的弹簧；减弱动态时缩短为 160ms 淡入。 */
@Composable
fun rememberNexioSheetEnter(label: String): Float {
    val reduceMotion = LocalReduceMotion.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    return animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) tween(160) else spring(dampingRatio = 0.9f, stiffness = 380f),
        label = label
    ).value
}
