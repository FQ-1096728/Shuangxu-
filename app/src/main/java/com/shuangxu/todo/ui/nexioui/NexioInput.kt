package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion

/**
 * NexioUI TextField（文档 9.1）：16dp 内边距、20dp 连续圆角、灰底容器，
 * 聚焦时底色向强调色浅染过渡、描边由透明淡入强调色。
 *
 * 只做视觉与聚焦动效，输入行为（单行 / 多行 / 占位符）与 BasicTextField 一致。
 */
@Composable
fun NexioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    singleLine: Boolean = true,
    minLines: Int = 1,
    cornerRadius: Dp = 20.dp,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // miuix 状态色过渡：150ms GlassMotion.navContent 曲线
    val focus by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = MiuixMotion.navContent(),
        label = "miuix-field-focus"
    )
    val shape = rememberNexioShape(cornerRadius)
    val container by animateColorAsState(
        targetValue = lerp(colors.miCardAlt, colors.accentSoft, focus * 0.55f),
        animationSpec = MiuixMotion.navContent(),
        label = "miuix-field-bg"
    )
    val borderColor = colors.accent.copy(alpha = focus * 0.85f)

    Row(
        modifier = modifier
            .clip(shape)
            .background(container, shape)
            .border(width = 1.5.dp, color = borderColor, shape = shape)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle.copy(color = colors.textTertiary),
                    maxLines = if (singleLine) 1 else Int.MAX_VALUE
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                textStyle = textStyle,
                singleLine = singleLine,
                minLines = minLines,
                interactionSource = interaction,
                cursorBrush = SolidColor(colors.accent)
            )
        }
        if (trailingIcon != null) trailingIcon()
    }
}
