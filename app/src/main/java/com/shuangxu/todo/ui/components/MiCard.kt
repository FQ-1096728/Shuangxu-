package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 小米官方风格分组卡片：纯色深灰圆角面，无玻璃光效。
 */
@Composable
fun MiCard(
    modifier: Modifier = Modifier,
    radius: Dp = 18.dp,
    color: Color = LocalShuangxuColors.current.miCard,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color, shape),
        content = content
    )
}
