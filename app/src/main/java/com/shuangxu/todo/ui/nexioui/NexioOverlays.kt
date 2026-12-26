package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixDialogMotion
import com.shuangxu.todo.ui.theme.MiuixSheetMotion
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.theme.NexioTheme

/**
 * NexioUI `OverlayDialog`（使用文档 13.1）：标题 / 摘要 / 内容槽的居中模态对话框。
 * 入场走 miuix `DialogMotion.Default`（0.82 / 0.3s 弹簧 + 长边收缩 60px 起始缩放），
 * 遮罩 300ms 减速淡入；需要自定义布局时直接用 [NexioOverlayDialog] + [NexioDialogCard]。
 */
@Composable
fun OverlayDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!show) return
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixDialogMotion.enter(),
        label = "miuix-overlay-dialog-enter"
    )
    val dim by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixDialogMotion.dimEnter,
        label = "miuix-overlay-dialog-dim"
    )
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val longerSidePx = with(density) {
        maxOf(configuration.screenWidthDp, configuration.screenHeightDp).dp.toPx()
    }
    val startScale = MiuixDialogMotion.centeredStartScale(longerSidePx)
    NexioOverlayDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * dim))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = enter.coerceIn(0f, 1f)
                        alpha = t
                        val s = startScale + (1f - startScale) * t
                        scaleX = s
                        scaleY = s
                    }
                    .clip(rememberNexioShape(26.dp))
                    .background(colors.sheetBackground)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp)
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = NexioTheme.textStyles.title3,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    if (summary != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = summary,
                            style = NexioTheme.textStyles.body2,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }
                content()
            }
        }
    }
}

/**
 * NexioUI `BlurBottomSheet`（使用文档 13.3）：贴底弹层。
 * 入场使用 miuix `SheetMotion.Default`（整屏高度滑入 0.9 / 0.38s + 300ms 遮罩淡入），
 * 顶部抓取条可下拉关闭（松手按速度 / 位移判定），减弱动态时直接出现 / 消失。
 */
@Composable
fun BlurBottomSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dimBackground: Boolean = true,
    sheetMaxWidth: Dp = 620.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!show) return
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixSheetMotion.slide,
        label = "miuix-bottom-sheet-enter"
    )
    val dim by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixSheetMotion.dimEnter,
        label = "miuix-bottom-sheet-dim"
    )
    var dragY by remember { mutableStateOf(0f) }
    val radius = LocalCornerRadius.current
    NexioOverlayDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (dimBackground) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * dim))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismissRequest
                        )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = modifier
                        .widthIn(max = sheetMaxWidth)
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = screenHeightPx * (1f - enter) + dragY
                        }
                        .clip(
                            NexioCornerShape(
                                topStart = radius + 10.dp,
                                topEnd = radius + 10.dp,
                                bottomEnd = 0.dp,
                                bottomStart = 0.dp
                            )
                        )
                        .background(colors.sheetBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        dragY = (dragY + amount).coerceAtLeast(0f)
                                    },
                                    onDragEnd = {
                                        if (dragY > 96.dp.toPx()) onDismissRequest() else dragY = 0f
                                    },
                                    onDragCancel = { dragY = 0f }
                                )
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(width = 38.dp, height = 4.dp)
                                .clip(NexioCapsuleShape)
                                .background(colors.textTertiary.copy(alpha = 0.5f))
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = title,
                            style = NexioTheme.textStyles.title3,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 16.dp),
                        content = content
                    )
                }
            }
        }
    }
}

/** 轻量文本按钮别名（NexioUI `FlatTextButton` 语义）。 */
@Composable
fun FlatTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = LocalShuangxuColors.current.accent
) {
    NexioTextButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled, color = color)
}

/** 轻量图标按钮别名（NexioUI `FlatIconButton` 语义）。 */
@Composable
fun FlatIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalShuangxuColors.current.textPrimary,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(NexioCapsuleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
