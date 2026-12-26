package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.haooz.softglass.backdrop.GlassBackdrop
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import com.shuangxu.todo.ui.theme.NexioPalette
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.ui.theme.rememberNexioPressScale

/**
 * NexioUI 基础容器与文字层（对应使用文档第 6 章 / 第 12.1 章）。
 *
 * 所有页面组件从这里取：
 * - [NexioText] / [SmallTitle]：文字只取 NexioTheme.textStyles 字号阶梯；
 * - [Card] / [CardDefaults]：20dp 连续曲率圆角 + Sink 按压缩放；
 * - [CardExpand]：miuix popupMorph 高度弹簧 + ListPopup 淡入淡出；
 * - [HorizontalDivider] / [VerticalDivider]：0.75dp 分割线；
 * - [Scaffold]：顶栏 / 底栏 / 浮层槽骨架。
 */

/** 页面级采样层（红线⑤：一个页面建一次 pageBackdrop，所有玻璃组件共用，不在组件/弹层内部新建）。 */
val LocalPageBackdrop = compositionLocalOf<GlassBackdrop?> { null }

/** 弹层采样层统一判定点（NexioUI `overlayDialogBackdrop`）。 */
fun overlayDialogBackdrop(pageBackdrop: GlassBackdrop?): GlassBackdrop? = pageBackdrop

/* ---------------------------------------------------------------- 文字 */

@Composable
fun NexioText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalShuangxuColors.current.textPrimary,
    style: TextStyle = NexioTheme.textStyles.main,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    lineHeight: TextUnit = TextUnit.Unspecified
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = maxLines,
        minLines = minLines,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        lineHeight = lineHeight,
        style = style
    )
}

object SmallTitleDefaults {
    /** 水平留白 12dp：与调用方列表的 16dp 叠加后接近 MIUI 小标题起始位置。 */
    val InsideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
}

@Composable
fun SmallTitle(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = NexioPalette.Muted,
    insideMargin: PaddingValues = SmallTitleDefaults.InsideMargin
) {
    Text(
        text = text,
        modifier = modifier.padding(insideMargin),
        style = NexioTheme.textStyles.subtitle.copy(fontWeight = FontWeight.Medium),
        color = textColor,
        maxLines = 1
    )
}

/* ---------------------------------------------------------------- 卡片 */

enum class PressFeedbackType { None, Sink }

data class CardColors(val color: Color, val contentColor: Color)

object CardDefaults {
    val CornerRadius: Dp = 20.dp
    val InsideMargin: PaddingValues = PaddingValues(0.dp)

    @Composable
    fun defaultColors(
        color: Color = LocalShuangxuColors.current.glassCard,
        contentColor: Color = LocalShuangxuColors.current.textPrimary
    ): CardColors = CardColors(color, contentColor)
}

/**
 * NexioUI `Card`：连续圆角实色卡片，内容按 [insideMargin] 内缩。
 * 传入 [onClick] 时整卡可点，[pressFeedbackType] = Sink 按压下沉 0.96。
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    colors: CardColors = CardDefaults.defaultColors(),
    onClick: (() -> Unit)? = null,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = rememberNexioShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val sink = if (pressFeedbackType == PressFeedbackType.Sink && onClick != null) {
        rememberNexioPressScale(interaction, pressedScale = 0.96f)
    } else 1f
    val indication = LocalIndication.current
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = sink
                scaleY = sink
            }
            .clip(shape)
            .background(colors.color, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = indication,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(insideMargin),
        content = content
    )
}

/**
 * 卡片内条件展开（对应 NexioUI `CardExpand`）：高度走 miuix popupMorph 弹簧（0.82 / 0.33s），
 * 淡入 200ms / 淡出 150ms 线性，减弱动态时直接出现 / 消失。
 */
@Composable
fun CardExpand(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = miuixMorphEnter(reduceMotion),
        exit = miuixMorphExit(reduceMotion)
    ) {
        content()
    }
}

/* ---------------------------------------------------------------- 分割线 */

object DividerDefaults {
    val Thickness: Dp = 0.75.dp
    val DividerColor: Color
        @Composable get() = LocalShuangxuColors.current.divider
}

@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = DividerDefaults.Thickness,
    color: Color = DividerDefaults.DividerColor
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = thickness / 2)
            .height(thickness)
            .background(color)
    )
}

/* ---------------------------------------------------------------- 脚手架 */

/**
 * NexioUI `Scaffold`：顶栏 / 底栏 / 浮层槽 + 内容区。
 * 本应用的页面各自处理系统栏 insets 与玻璃顶栏，这里提供与库一致的骨架 API。
 */
@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    snackbarHost: @Composable () -> Unit = {},
    popupHost: @Composable () -> Unit = {},
    containerColor: Color = LocalShuangxuColors.current.background,
    content: @Composable (PaddingValues) -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(containerColor)
    ) {
        content(PaddingValues(0.dp))
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { topBar() }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            bottomBar()
            when (floatingActionButtonPosition) {
                FabPosition.Start -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) { floatingActionButton() }
                FabPosition.Center -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { floatingActionButton() }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) { floatingActionButton() }
            }
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { snackbarHost() }
        popupHost()
    }
}

enum class FabPosition { Start, Center, End }

/** 页面滚动容器：统一使用 Nexio 连续边缘样式（此处保留标准滚动，交由各页面自己布局内容）。 */
@Composable
fun NexioScrollColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState()),
        content = content
    )
}
