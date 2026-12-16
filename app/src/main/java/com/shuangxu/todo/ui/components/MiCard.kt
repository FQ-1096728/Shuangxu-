package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 通用卡片容器。
 *
 * - 不传 color：走小米官方扁平实色卡片表面（默认 Regular 档，见 [SoftGlassSurface]），
 *   事项卡片、设置分组、笔记卡片等全部自动获得纯白 / 深灰大圆角卡片，无渐变无投影；
 * - 显式传 color：保持纯色块，用于弹层内的轨道块、报告区这类不需要卡片投影的地方。
 */
@Composable
fun MiCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    color: Color = Color.Unspecified,
    tier: GlassTier = GlassTier.Regular,
    content: @Composable BoxScope.() -> Unit
) {
    if (color == Color.Unspecified) {
        SoftGlassSurface(modifier = modifier, radius = radius, tier = tier, content = content)
        return
    }
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color, shape),
        content = content
    )
}
