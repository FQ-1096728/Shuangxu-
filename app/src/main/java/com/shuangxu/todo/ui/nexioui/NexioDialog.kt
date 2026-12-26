package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixDialogMotion
import com.shuangxu.todo.ui.theme.MiuixSheetMotion

/**
 * 居中对话框卡片：采用 miuix `DialogMotion.Default` 的居中展现形态 ——
 * 从 `centeredDialogStartScale`（长边收缩 60px，最小 0.8）用 0.82/0.3s 弹簧放大并淡入。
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
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val longerSidePx = with(density) {
        maxOf(configuration.screenWidthDp, configuration.screenHeightDp).dp.toPx()
    }
    val startScale = MiuixDialogMotion.centeredStartScale(longerSidePx)

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixDialogMotion.enter(),
        label = "miuix-dialog-enter"
    )
    val shape = rememberNexioShape(cornerRadius)
    Column(
        modifier = modifier
            .graphicsLayer {
                val t = enter.coerceIn(0f, 1f)
                alpha = t
                val scale = startScale + (1f - startScale) * t
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(colors.sheetBackground, shape)
            .padding(padding),
        content = content
    )
}

/** 底部面板统一入场进度：miuix `SheetMotion.Default`，0.9/0.38s 整屏高度滑入。 */
@Composable
fun rememberNexioSheetEnter(label: String): Float {
    val reduceMotion = LocalReduceMotion.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    return animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixSheetMotion.slide,
        label = label
    ).value
}
