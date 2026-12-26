package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.components.NexioSwitch
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale

/**
 * NexioUI 偏好设置项（使用文档第 11 章）：
 * - [BasicComponent]：底层行容器，标题 / 摘要 / 起始动作 / 尾部动作 / 底部动作；
 * - [ArrowPreference]：右侧自带箭头的跳转行；
 * - [SwitchPreference]：标题 + 摘要 + 内置开关，整行可点切换；
 * - [CheckboxPreference]：标题 + 摘要 + 内置勾选（Start / End 两种位置）。
 *
 * 交互统一为 miuix 按压缩放（pressDown 0.15s / pressUp 0.30s）+ 淡底高亮，减弱动态时不缩放。
 */

data class BasicComponentColors(val color: Color, val disabledColor: Color)

object BasicComponentDefaults {
    val InsideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

    @Composable
    fun titleColor(): BasicComponentColors {
        val c = LocalShuangxuColors.current
        return BasicComponentColors(c.miTextPrimary, c.textTertiary)
    }

    @Composable
    fun summaryColor(): BasicComponentColors {
        val c = LocalShuangxuColors.current
        return BasicComponentColors(c.miTextSecondary, c.textTertiary)
    }
}

@Composable
fun BasicComponent(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    titleColor: BasicComponentColors = BasicComponentDefaults.titleColor(),
    summaryColor: BasicComponentColors = BasicComponentDefaults.summaryColor(),
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.985f, enabled = enabled && onClick != null)
    val bg by animateNexioColor(
        targetValue = if (onClick != null && pressed) colors.miCardAlt.copy(alpha = 0.6f) else Color.Transparent
    )
    val shape = rememberNexioShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(insideMargin)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (startAction != null) {
                startAction()
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = NexioTheme.textStyles.main.copy(fontWeight = FontWeight.Medium),
                    color = if (enabled) titleColor.color else titleColor.disabledColor,
                    maxLines = 2
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = NexioTheme.textStyles.body2,
                        color = if (enabled) summaryColor.color else summaryColor.disabledColor,
                        maxLines = 2
                    )
                }
            }
            if (endActions != null) {
                endActions()
            }
        }
        if (content != null) {
            Spacer(Modifier.height(6.dp))
            content()
        }
        if (bottomAction != null) {
            Spacer(Modifier.height(8.dp))
            bottomAction()
        }
    }
}

@Composable
fun ArrowPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val colors = LocalShuangxuColors.current
    BasicComponent(
        title = title,
        modifier = modifier,
        summary = summary,
        startAction = startAction,
        endActions = {
            if (endActions != null) endActions()
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = NexioIcons.ChevronRight,
                contentDescription = null,
                tint = colors.miTextSecondary,
                modifier = Modifier.size(17.dp)
            )
        },
        bottomAction = bottomAction,
        insideMargin = insideMargin,
        onClick = onClick,
        enabled = enabled
    )
}

@Composable
fun SwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    enabled: Boolean = true
) {
    BasicComponent(
        title = title,
        modifier = modifier,
        summary = summary,
        startAction = startAction,
        endActions = {
            if (endActions != null) endActions()
            NexioSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        },
        bottomAction = bottomAction,
        insideMargin = insideMargin,
        onClick = if (enabled) ({ onCheckedChange(!checked) }) else null,
        enabled = enabled
    )
}

enum class CheckboxLocation { Start, End }

@Composable
fun CheckboxPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    checkboxLocation: CheckboxLocation = CheckboxLocation.Start,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    enabled: Boolean = true
) {
    val colors = LocalShuangxuColors.current
    val box: @Composable () -> Unit = {
        val mark = if (checked) colors.accent else colors.glassTrack
        Column(
            modifier = Modifier
                .size(22.dp)
                .clip(NexioCapsuleShape)
                .background(mark),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (checked) {
                Icon(
                    imageVector = NexioIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
    BasicComponent(
        title = title,
        modifier = modifier,
        summary = summary,
        startAction = when (checkboxLocation) {
            CheckboxLocation.Start -> startAction ?: box
            CheckboxLocation.End -> startAction
        },
        endActions = {
            if (endActions != null) endActions()
            if (checkboxLocation == CheckboxLocation.End) {
                Spacer(Modifier.width(8.dp))
                box()
            }
        },
        bottomAction = bottomAction,
        insideMargin = insideMargin,
        onClick = onCheckedChange?.let { cb -> { if (enabled) cb(!checked) } },
        enabled = enabled
    )
}
