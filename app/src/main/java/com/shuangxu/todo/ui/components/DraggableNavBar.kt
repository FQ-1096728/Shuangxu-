package com.shuangxu.todo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shuangxu.todo.data.Pages
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.util.rememberSystemNav
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun pageMeta(page: String): Pair<ImageVector, String> = when (page) {
    Pages.TODAY -> Icons.Rounded.WbSunny to "今日"
    Pages.ALL -> Icons.AutoMirrored.Rounded.List to "全部"
    Pages.DONE -> Icons.Rounded.CheckCircle to "已完成"
    Pages.CALENDAR -> Icons.Rounded.CalendarMonth to "日历"
    else -> Icons.AutoMirrored.Rounded.List to "页面"
}

/**
 * 底部导航栏：功能层玻璃材质。
 *
 * 布局按栏宽均分格子：格子宽 = (栏宽 - 两端内缩) / 页数，
 * 因此图标、文字、强调块三者永远同一中心线，最后一格也不会顶到胶囊圆角上被裁。
 *
 * 交互只有一条主路径：椭圆强调块是「滑块」，按住它左右拖动即可切页，
 * 松手吸附到最近一页；条目只负责点击。
 */
@Composable
fun DraggableNavBar(
    order: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    hapticEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    // 底部让位跟着系统导航方式走：三键条 48dp 是实心区域，手势条只需留呼吸间距。
    // 用 insets 实测而不是写死 48dp，否则在 24dp 的小屏三键条或手势模式下都会偏。
    val nav = rememberSystemNav()

    // NexioUI BottomBarDefaults：胶囊高 56dp、选中滑块上下各内缩 4dp（高 48、圆角 24）。
    val barHeight = 56.dp
    val pillRadius = 28.dp

    val items = order
    val selectedIndex = items.indexOf(selected).coerceIn(0, (items.lastIndex).coerceAtLeast(0))

    Row(
        // 上 12dp 保持原样；下边距 = 系统导航区 + 呼吸间距，导航方式切换后自动生效
        modifier = modifier.padding(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = nav.bottomSpace
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppleGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(barHeight),
            radius = pillRadius,
            glowEnabled = true
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val count = items.size.coerceAtLeast(1)
                // Nexio CapsuleSlider：滑块上下各内缩 4dp（56 - 8 = 48dp，圆角 24dp），
                // 横向同样从两端内缩 4dp，每页一格，与胶囊外轮廓等距贴合。
                val endInset = 4.dp
                val slotWidth = ((maxWidth - endInset * 2) / count).coerceAtLeast(44.dp)
                val pillHeight = 48.dp
                val pillWidth = slotWidth
                val pillPad = (slotWidth - pillWidth) / 2
                val pillTop = (barHeight - pillHeight) / 2

                val slotPx = with(density) { slotWidth.toPx() }
                val pillPadPx = with(density) { pillPad.toPx() }
                val endInsetPx = with(density) { endInset.toPx() }
                val pillWidthPx = with(density) { pillWidth.toPx() }
                val pillHeightPx = with(density) { pillHeight.toPx() }
                val pillTopPx = with(density) { pillTop.toPx() }

                // 强调块位置 = 动画基准位 basePos + 拖动偏移 dragX（都用 px）。
                // 拖动期间只写 dragX（手势作用域是受限挂起上下文，不能直接调 snapTo），
                // 松手后再把偏移并回基准位，并吸附到目标页。
                val basePos = remember(slotPx) { Animatable(selectedIndex * slotPx) }
                var dragX by remember { mutableFloatStateOf(0f) }
                var dragging by remember { mutableStateOf(false) }
                var hapticIndex by remember { mutableIntStateOf(selectedIndex) }
                val maxIndex = items.lastIndex.coerceAtLeast(0)

                LaunchedEffect(selectedIndex, slotPx, dragging) {
                    if (!dragging) {
                        if (dragX != 0f) {
                            basePos.snapTo(basePos.value + dragX)
                            dragX = 0f
                        }
                        basePos.animateTo(
                            targetValue = selectedIndex * slotPx,
                            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1f, stiffness = 420f)
                        )
                    }
                }

                val lift by animateFloatAsState(
                    targetValue = if (dragging) 1.04f else 1f,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 900f),
                    label = "nav-pill-lift"
                )
                // 选中页切换时强调块轻轻鼓一下再回落，给出明确的「落位」反馈
                val pillPulse = remember { Animatable(1f) }
                LaunchedEffect(selectedIndex) {
                    if (reduceMotion) {
                        pillPulse.snapTo(1f)
                    } else {
                        pillPulse.snapTo(1.06f)
                        pillPulse.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(items, selectedIndex, slotPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                // 命中区跟着强调块实时移动：任意一页上都能按住拖动
                                val pillLeft = endInsetPx + basePos.value + dragX + pillPadPx
                                val onPill = down.position.x in pillLeft..(pillLeft + pillWidthPx) &&
                                    down.position.y in pillTopPx..(pillTopPx + pillHeightPx)
                                if (!onPill) return@awaitEachGesture

                                // 吞掉这次按下，避免条目自己也进入按压/点击流程
                                down.consume()
                                dragging = true
                                hapticIndex = ((basePos.value + dragX) / slotPx)
                                    .roundToInt()
                                    .coerceIn(0, maxIndex)

                                val startX = down.position.x
                                var lastX = startX
                                var moved = false

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    val dx = change.position.x - lastX
                                    lastX = change.position.x
                                    if (!moved && abs(change.position.x - startX) > viewConfiguration.touchSlop) {
                                        moved = true
                                    }
                                    if (moved) {
                                        change.consume()
                                        // 拖动范围锁在首尾两页之间
                                        dragX = (dragX + dx).coerceIn(
                                            -basePos.value,
                                            maxIndex * slotPx - basePos.value
                                        )
                                        val nearest = ((basePos.value + dragX) / slotPx)
                                            .roundToInt()
                                            .coerceIn(0, maxIndex)
                                        if (nearest != hapticIndex) {
                                            hapticIndex = nearest
                                            if (hapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                }

                                dragging = false
                                if (moved) {
                                    val target = ((basePos.value + dragX) / slotPx)
                                        .roundToInt()
                                        .coerceIn(0, maxIndex)
                                    items.getOrNull(target)?.let { if (it != selected) onSelect(it) }
                                }
                            }
                        }
                ) {
                    // 椭圆强调块（画在条目下层）
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (endInsetPx + basePos.value + dragX + pillPadPx).roundToInt(),
                                    y = pillTop.roundToPx()
                                )
                            }
                            .size(pillWidth, pillHeight)
                            .graphicsLayer {
                                scaleX = lift * pillPulse.value
                                scaleY = lift * pillPulse.value
                            }
                            .clip(RoundedCornerShape(pillHeight / 2))
                            // 选中滑块：半透明白色同心胶囊 + 白色描边，叠在模糊玻璃底栏上更有层次
                            .background(
                                Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.38f),
                                RoundedCornerShape(pillHeight / 2)
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = if (colors.isDark) 0.20f else 0.70f),
                                RoundedCornerShape(pillHeight / 2)
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = endInset),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        items.forEach { page ->
                            val (icon, label) = pageMeta(page)
                            NavItem(
                                label = label,
                                icon = icon,
                                selected = page == selected,
                                slotWidth = slotWidth,
                                onClick = { onSelect(page) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        // 圆形添加按钮：Nexio 底栏右侧独立 56dp 圆钮，与胶囊同高
        val addInteraction = remember { MutableInteractionSource() }
        AppleGlassSurface(
            modifier = Modifier
                .size(56.dp)
                .clickable(interactionSource = addInteraction, indication = null) { onAdd() },
            radius = 28.dp,
            glowEnabled = true,
            interactionSource = addInteraction
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "添加待办",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * 导航条目：图标与文字保持单色高对比，选中态靠强调背景与字重表达，
 * 不用彩色 glyph。图标占位固定 38dp，选中与否不改变行高，文字不会上下跳。
 */
@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    slotWidth: Dp,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-item-press"
    )

    // Nexio 底栏：图标与文字由「未选中 55% → 选中 92%」连续变化，选中图标同步放大到 1.0
    val selectProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduceMotion) snap()
        else spring(dampingRatio = 0.86f, stiffness = 520f),
        label = "nav-item-select"
    )
    val glyph = colors.textPrimary
    val glyphAlpha = 0.55f + (0.92f - 0.55f) * selectProgress
    val iconScale = 0.94f + 0.06f * selectProgress

    Column(
        modifier = Modifier
            .width(slotWidth)
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = glyph.copy(alpha = glyphAlpha),
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = glyph.copy(alpha = glyphAlpha)
        )
    }
}
