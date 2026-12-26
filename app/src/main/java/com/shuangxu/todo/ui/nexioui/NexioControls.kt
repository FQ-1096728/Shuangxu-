package com.shuangxu.todo.ui.nexioui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import kotlin.math.roundToInt
import com.shuangxu.todo.ui.theme.NexioPalette

/**
 * NexioUI 风格按钮 / 胶囊 / 分段控件 / 图标按钮。
 *
 * 共同口径（对齐 NexioUI 文档第 7、8 章）：
 * - 圆角走连续曲率（[NexioShape]），填充按钮 16dp、最小高度 40dp；
 * - 按压不是水波纹而是「下沉」：按下缩到 0.94–0.96，松手弹性回位；
 * - 底色 / 文字颜色走短过渡，禁用态降透明度而不是换一整套颜色。
 */

/** NexioUI 填充按钮：主色填充或次级灰底，按压下沉 0.94。 */
@Composable
fun NexioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    icon: ImageVector? = null,
    cornerRadius: Dp = 16.dp,
    height: Dp = 42.dp,
    contentHorizontalPadding: Dp = 16.dp
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.94f, enabled = enabled)
    val shape = rememberNexioShape(cornerRadius)
    val bg by animateNexioColor(
        when {
            !enabled && primary -> colors.accent.copy(alpha = 0.28f)
            !enabled -> colors.miCardAlt.copy(alpha = 0.5f)
            primary -> colors.accent
            else -> colors.miCardAlt
        }
    )
    val fg by animateNexioColor(
        when {
            !enabled -> colors.textTertiary
            primary -> Color.White
            else -> colors.textPrimary
        }
    )
    Row(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() }
            .padding(horizontal = contentHorizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(height * 0.42f))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 无底色的文本按钮（弹层里的「取消」等），按压同样下沉。 */
@Composable
fun NexioTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color? = null,
    height: Dp = 40.dp
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.94f, enabled = enabled)
    val shape = rememberNexioShape(12.dp)
    val fg = color ?: if (enabled) colors.accent else colors.textTertiary
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = fg, fontWeight = FontWeight.Medium)
    }
}

/** 圆形图标按钮（FlatIconButton / 顶栏与弹层头部按钮），按压缩到 0.9。 */
@Composable
fun NexioIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    containerColor: Color = Color.Transparent,
    contentColor: Color? = null,
    pressedScale: Float = 0.9f
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, pressedScale = pressedScale, enabled = enabled)
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(NexioCapsuleShape)
            .background(containerColor)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor ?: if (enabled) colors.accent else colors.textTertiary,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** 筛选 / 标签胶囊：选中强调色填充，未选中灰底，按压下沉 0.94。 */
@Composable
fun NexioChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    height: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
    contentHorizontalPadding: Dp = 14.dp,
    unselectedContentColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified
) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.94f, enabled = enabled)
    val shape = rememberNexioShape(cornerRadius)
    val bg by animateNexioColor(
        when {
            !enabled -> colors.miCardAlt.copy(alpha = 0.5f)
            selected -> colors.accent
            unselectedContainerColor != Color.Unspecified -> unselectedContainerColor
            else -> colors.miCardAlt
        }
    )
    val fg by animateNexioColor(
        when {
            !enabled -> colors.textTertiary
            selected -> Color.White
            unselectedContentColor != Color.Unspecified -> unselectedContentColor
            else -> colors.textPrimary
        }
    )
    Row(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() }
            .padding(horizontal = contentHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 分段控件的一段：文案 + 可选图标 / 彩色圆点（优先级用）。 */
data class NexioSegment(
    val label: String,
    val icon: ImageVector? = null,
    val dotColor: Color? = null
)

/**
 * NexioUI SegmentedControl（胶囊滑块）：灰底轨道 + 一块弹簧滑动的「白色胶囊」。
 *
 * 选中项由一块独立滑块做位移动画（含轻微过冲），文字 / 图标颜色跟着短过渡；
 * 每段按压都有 0.94 下沉；`selectedIndex` 传 -1 表示当前没有选中项（不显示滑块）。
 */
@Composable
fun NexioSegmentedControl(
    options: List<NexioSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    cornerRadius: Dp = 14.dp,
    enabled: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val count = options.size
    val inset = 3.dp
    val trackShape = rememberNexioShape(cornerRadius)
    val pillShape = rememberNexioShape((cornerRadius - inset).coerceAtLeast(0.dp))
    val pillColor = if (colors.isDark) NexioPalette.PillTrackDark else Color.White
    val activeText = if (colors.isDark) Color.White else colors.accent
    val inactiveText = colors.textSecondary

    var trackWidthPx by remember { mutableIntStateOf(0) }
    val insetPx = with(density) { inset.toPx() }
    val pillWidthPx = if (trackWidthPx > insetPx * 2 && count > 0) {
        (trackWidthPx - insetPx * 2) / count
    } else 0f
    val pillPos = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, trackWidthPx) {
        if (pillWidthPx <= 0f) return@LaunchedEffect
        val target = insetPx + selectedIndex * pillWidthPx
        if (!placed) {
            pillPos.snapTo(if (selectedIndex in options.indices) target else insetPx)
            placed = true
        } else {
            // miuix `GlassMotion.default`：分段控件选中滑块弹簧（0.95 / 0.35s）
            pillPos.animateTo(
                targetValue = if (selectedIndex in options.indices) target else insetPx,
                animationSpec = if (reduceMotion) snap() else MiuixMotion.default()
            )
        }
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(trackShape)
            .background(colors.miCardAlt, trackShape)
            .onSizeChanged { trackWidthPx = it.width }
            .padding(inset)
    ) {
        if (pillWidthPx > 0f && selectedIndex in options.indices) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillPos.value.roundToInt(), 0) }
                    .width(with(density) { pillWidthPx.toDp() })
                    .fillMaxHeight()
                    .then(
                        if (colors.isDark) Modifier
                        else Modifier.shadow(
                            elevation = 2.dp,
                            shape = pillShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.10f)
                        )
                    )
                    .clip(pillShape)
                    .background(pillColor, pillShape)
            )
        }
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, segment ->
                val active = index == selectedIndex
                val interaction = remember(index) { MutableInteractionSource() }
                val scale = rememberNexioPressScale(interaction, pressedScale = 0.94f, enabled = enabled)
                val fg by animateNexioColor(
                    when {
                        !enabled -> colors.textTertiary
                        active -> activeText
                        else -> inactiveText
                    }
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(pillShape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = interaction,
                            indication = null
                        ) { onSelect(index) }
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (segment.dotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(NexioCapsuleShape)
                                .background(segment.dotColor)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    if (segment.icon != null) {
                        Icon(
                            imageVector = segment.icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(height * 0.40f)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = segment.label,
                        style = textStyle,
                        color = fg,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 分段控件的「带平滑尺寸」版本用于宽度不固定的场景（如固定两段的形态切换）：
 * 由调用方给定宽度即可，内部仍是同一个滑动胶囊。
 */

/** 规则进度条（NexioUI ProgressBar）：圆头轨道 + 弹簧推进的填充 + 右侧细刻度。 */
@Composable
fun NexioProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    color: Color = LocalShuangxuColors.current.accent,
    trackColor: Color = color.copy(alpha = 0.18f),
    segments: Int = 0
) {
    val reduceMotion = LocalReduceMotion.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        // miuix `Slider` 的落位弹簧（SettlingProgressAnimationSpec，0.96 / 322）
        animationSpec = if (reduceMotion) snap() else MiuixMotion.sliderSettling(),
        label = "miuix-progress"
    )
    val shape = rememberNexioShape(height / 2)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(trackColor, shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(shape)
                .background(color, shape)
        )
        if (segments > 1) {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                repeat(segments - 1) { index ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(Color.White.copy(alpha = 0.55f))
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
