package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.shuangxu.todo.ui.glass.isLiveGlassSupported
import com.shuangxu.todo.ui.glass.rememberProgressiveBlurEffects
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor

/** 二级页面顶栏（返回按钮 + 标题）不含状态栏的高度 */
val GlassPageHeaderBarHeight: Dp = 64.dp

/** 二级页面内容需要让出的顶部距离：状态栏 + 玻璃顶栏高度 */
@Composable
fun rememberGlassHeaderInset(): Dp {
    val density = LocalDensity.current
    return with(density) { WindowInsets.statusBars.getTop(density).toDp() } + GlassPageHeaderBarHeight
}

/**
 * 统一的二级页面玻璃顶栏：设置、关于软件、桌面小部件预览共用。
 *
 * 控件位置、返回按钮样式、标题字号与主页顶栏同一套语汇；外层必须放在
 * [SoftGlassTopChrome] 里，才能与主页一致的渐进模糊通透效果。
 */
@Composable
fun SoftGlassPageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val backBg by animateNexioColor(
        targetValue = if (pressed) colors.miCardAlt else Color.Transparent,
        durationMillis = 140
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(backBg)
                .clickable(interactionSource = interaction, indication = null) { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = colors.miTextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = colors.miTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val RectShapeBlock: () -> Shape = { RectangleShape }

/**
 * 顶栏柔光玻璃浮层：与参考项目 ProgressiveBlurTopBar 同一条路径。
 *
 * 顶栏不是一整块均匀糊玻璃，而是「渐进模糊」：顶部最糊（最大半径 10.8dp），
 * 沿 Y 轴往下连续变清、底部渐隐到透明，因此标题与按钮清晰、下方滚动内容只在
 * 靠近状态栏的那一段被糊成柔和色带（与 Xiaomi COUI 原生顶栏一致）。
 *
 * 实现：`drawBackdrop` 采下整页内容，再交给 AGSL 着色器做 24 点螺旋变半径高斯 +
 * 9 点降噪，并混入 20% 表面色；不依赖 RenderEffect 模糊，Android 13+ 全量生效。
 *
 * 没有采样源 / 降低透明度 / 高对比度 / Android 12 以下时退回实色底。
 */
@Composable
fun SoftGlassTopChrome(
    backdrop: GlassBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val highContrast = LocalHighContrast.current
    val reduceTransparency = LocalReduceTransparency.current
    val active = backdrop != null &&
        isLiveGlassSupported() &&
        !reduceTransparency && !highContrast

    val tint = if (colors.isDark) Color(0xFF121214) else Color(0xFFF4F4F4)
    val effects = rememberProgressiveBlurEffects(
        key = "shuangxu_top_chrome_progressive",
        tintColor = tint
    )

    Box(
        modifier = modifier
            // 顶栏浮在内容之上：空白处的点击 / 滑动不再穿透到下面的列表卡片；
            // 子按钮（标题、设置、横幅、排序）先处理事件，已消费的不会被这里拦掉
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        event.changes.forEach { change ->
                            if (!change.isConsumed) change.consume()
                        }
                    }
                }
            }
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBackdrop(
                        backdrop = backdrop!!,
                        shape = RectShapeBlock,
                        effects = effects,
                        shadow = null,
                    )
            )
            // 顶部薄纱：给状态栏 / 标题 / 按钮垫一层由浓到淡的表面色，
            // 滚动的高对比内容从下方穿过时也不会把文字衬花；所有页面共用同一个比例
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.background.copy(alpha = 0.42f),
                                colors.background.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )
            )
        } else {
            Box(modifier = Modifier.matchParentSize().background(colors.background))
        }
        content()
    }
}
