package com.shuangxu.todo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.shadow.Shadow
import com.haooz.softglass.glass.BarFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.shape.ContinuousCapsule
import com.shuangxu.todo.data.Pages
import com.shuangxu.todo.ui.glass.DampedDragAnimation
import com.shuangxu.todo.ui.glass.isLiveGlassSupported
import com.shuangxu.todo.ui.glass.liquidLens
import com.shuangxu.todo.ui.glass.rememberChromeGlassStyle
import com.shuangxu.todo.ui.glass.rememberGlassBackdrop
import com.shuangxu.todo.ui.glass.rememberLiveGlassEffects
import com.shuangxu.todo.ui.theme.DecelerateEasing
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.util.rememberSystemNav
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme

internal fun pageMeta(page: String): Pair<ImageVector, String> = when (page) {
    Pages.TODAY -> NexioIcons.WbSunny to "今日"
    Pages.ALL -> NexioIcons.List to "全部"
    Pages.DONE -> NexioIcons.CheckCircle to "已完成"
    Pages.CALENDAR -> NexioIcons.CalendarMonth to "日历"
    else -> NexioIcons.List to "页面"
}

/** 底栏选中滑块液态透镜的 AGSL 程序键（与参考项目 LiquidGlassBottomBar 同一个名字）。 */
private const val LIQUID_SLIDER_LENS_KEY = "ShuangxuLiquidNavSliderLens"

/** 拖动惯性摆动（参考项目 panelOffset）的减速曲线，对齐 miuix 弹层使用的 DecelerateEasing(1.5)。 */
private val NavPanelEasing = DecelerateEasing(1.5f)

/** 胶囊与新建圆钮的静止间距（同参考项目 10dp）：静止时大于融球 reach 8dp，不粘连。 */
private val NavBarCircleGap = 10.dp

/** 底栏按压进度的读取句柄：组合期只挂闭包，布局测量期才读动画快照值，避免组合期重组。 */
private class NavPressHolder {
    var provider: (() -> Float)? = null
    fun progress(): Float = provider?.invoke() ?: 0f
}

/**
 * 底部导航栏：功能层柔光玻璃材质。
 *
 * 布局按栏宽均分格子：格子宽 = (栏宽 - 两端内缩) / 页数，
 * 因此图标、文字、强调块三者永远同一中心线，最后一格也不会顶到胶囊圆角上被裁。
 *
 * 玻璃与动效全部照搬参考项目 NexioSchedule 的液态玻璃底栏（LiquidGlassBottomBar）：
 * - 胶囊：SoftGlass `drawBackdrop` —— 采样列表实时内容，6dp 模糊 + AGSL 柔光着色器（倒角折射、
 *   方向光、压暗调色），连续胶囊形状裁剪，不画整体投影；
 * - 选中滑块：独立一层 `drawBackdrop`，采样「页面内容 + 底栏副本」，按压 / 拖动时跑 liquidLens
 *   液态透镜着色器（10dp 透镜带、14dp 位移、色散随按压进度升起），并叠 3% 压暗 + 白色描边 + 投影；
 * - 动效：`DampedDragAnimation` 驱动 —— 按住滑块：底栏放大（+12dp/栏宽）、所有 tab 放大到 1.2×、
 *   滑块弹性放大到 78/56；拖动跟手并带 4dp 惯性摆动；松手带速度吸附到最近一页再回弹。
 *
 * 无采样源 / 降低透明度 / 高对比度 / Android 12 以下退回扁平云母底与原拖动逻辑。
 */
@Composable
fun DraggableNavBar(
    order: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    hapticEnabled: Boolean = true,
    backdrop: GlassBackdrop? = null,
    /** 新建圆钮在窗口里的位置：供新建面板从按钮位置「液化」展开 */
    onAddBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    /** 新建圆钮自身的不透明度来源（0..1）：液化展开时真实按钮淡出，由弹层里的圆钮接棒 */
    addButtonAlpha: () -> Float = { 1f },
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    // 底部让位跟着系统导航方式走：三键条 48dp 是实心区域，手势条只需留呼吸间距。
    val nav = rememberSystemNav()

    // NexioUI BottomBarDefaults：胶囊高 56dp、选中滑块上下各内缩 4dp（高 48、圆角 24）。
    val barHeight = 56.dp

    val glassActive = backdrop != null &&
        isLiveGlassSupported() &&
        !reduceTransparency && !highContrast
    // 胶囊按压进度句柄：父级间距在测量期按它收紧（融球只认布局几何）
    val pressHolder = remember { NavPressHolder() }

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
        Box(
            modifier = Modifier
                .weight(1f)
                .height(barHeight)
        ) {
            if (glassActive) {
                LiquidGlassNavPill(
                    items = order,
                    selected = selected,
                    onSelect = onSelect,
                    backdrop = backdrop!!,
                    hapticEnabled = hapticEnabled,
                    barHeight = barHeight,
                    pressHolder = pressHolder
                )
            } else {
                MicaNavPill(
                    items = order,
                    selected = selected,
                    onSelect = onSelect,
                    hapticEnabled = hapticEnabled,
                    barHeight = barHeight
                )
            }
        }

        // 胶囊↔圆钮间距：静止 10dp，按住 / 拖动时随按压进度收到 0dp。
        // SoftGlass 融球按「布局几何」判定间隙（忽略 graphicsLayer 缩放），只放大图层不会成桥，
        // 所以这里在测量期真实收紧布局间距：胶囊向右伸向圆钮，两块玻璃之间融出颈部（黑滴），
        // 松手回弹时间隙重新拉开、颈部拉丝断开。间距里的按压进度在测量期读取，不进组合。
        Spacer(
            Modifier.layout { measurable, constraints ->
                val p = pressHolder.progress().coerceIn(0f, 1f)
                val gap = (NavBarCircleGap * (1f - p)).roundToPx().coerceIn(0, constraints.maxWidth)
                val placeable = measurable.measure(constraints.copy(minWidth = gap, maxWidth = gap))
                layout(gap, placeable.height) { placeable.place(0, 0) }
            }
        )

        // 圆形添加按钮：Nexio 底栏右侧独立 56dp 圆钮，与胶囊同高（同一套 SoftGlass 表面）
        val addInteraction = remember { MutableInteractionSource() }
        AppleGlassSurface(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    val v = addButtonAlpha()
                    alpha = v
                    val s = 0.9f + 0.1f * v
                    scaleX = s
                    scaleY = s
                }
                .onGloballyPositioned { onAddBounds(it.boundsInWindow()) }
                .clickable(interactionSource = addInteraction, indication = null) { onAdd() },
            radius = 28.dp,
            glowEnabled = true,
            interactionSource = addInteraction,
            backdrop = backdrop,
            blurRadius = 6.dp,
            shaderKey = "shuangxu_nav_add_circle",
            capsule = true,
            melt = true,
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = NexioIcons.Add,
                    contentDescription = "添加待办",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * 液态玻璃底栏胶囊：与参考项目 LiquidGlassBottomBar 同构。
 */
@Composable
private fun LiquidGlassNavPill(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    backdrop: GlassBackdrop,
    hapticEnabled: Boolean,
    barHeight: Dp,
    pressHolder: NavPressHolder
) {
    val colors = LocalShuangxuColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val count = items.size.coerceAtLeast(1)
    val maxIndex = (count - 1).coerceAtLeast(0)
    val selectedIndex = items.indexOf(selected).coerceIn(0, maxIndex)
    val latestSelectedPage by rememberUpdatedState(selected)
    val latestItems by rememberUpdatedState(items)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // 滑块上下各内缩 4dp（56 - 8 = 48dp，圆角 24dp），横向每页一格，与胶囊外轮廓等距贴合
        val endInset = 4.dp
        val slotWidth = ((maxWidth - endInset * 2) / count).coerceAtLeast(44.dp)
        val sliderHeight = barHeight - 8.dp
        val slotPx = with(density) { slotWidth.toPx() }
        val endInsetPx = with(density) { endInset.toPx() }
        val barWidthPx = with(density) { maxWidth.toPx() }

        val shapeBlock: () -> Shape = remember { { ContinuousCapsule() } }
        val style = rememberChromeGlassStyle(
            isDark = colors.isDark,
            tone = BrightLargeTone,
            fill = BarFill
        )
        // 栏玻璃：6dp 模糊 + 实时柔光着色器（与参考 barEffects 同一条链）
        val barEffects = rememberLiveGlassEffects(
            style = style,
            key = "shuangxu_nav_bar_glass",
            blurRadius = 6.dp
        )
        // 滑块采样源 = 页面内容 + 底栏副本（参考 rememberCombinedBackdrop(backdrop, tabsBackdrop)）
        val tabsBackdrop = rememberGlassBackdrop()
        val sliderBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

        val animationScope = rememberCoroutineScope()
        val latestSelected by rememberUpdatedState(selectedIndex)
        var currentIndex by remember(count) {
            mutableIntStateOf(latestSelected.coerceIn(0, maxIndex))
        }
        // 按压缩放比：滑块 78/56、底栏 +16dp/栏宽、tab 1 → 1.2（参考原值）
        val pressedScale = 78f / 56f
        // onDrag 里读的格子宽用状态持有，避免闭包捕获首帧值
        val slotPxState = remember { mutableFloatStateOf(slotPx) }
        slotPxState.floatValue = slotPx

        val offsetAnimation = remember { Animatable(0f) }
        // 拖动惯性摆动：4dp × 偏移比例 × EaseOut，参考 panelOffset
        val panelOffset by remember(density, barWidthPx) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / barWidthPx.coerceAtLeast(1f)).fastCoerceIn(-1f, 1f)
                with(density) { 4.dp.toPx() * fraction.sign * NavPanelEasing.transform(abs(fraction)) }
            }
        }

        val dampedDragAnimation = remember(animationScope, count) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = latestSelected.coerceIn(0, maxIndex).toFloat(),
                valueRange = 0f..maxIndex.toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = pressedScale,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, maxIndex)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, MiuixMotion.navShowHide())
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / slotPxState.floatValue.coerceAtLeast(1f))
                            .fastCoerceIn(0f, maxIndex.toFloat())
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }

        // 把按压进度读取闭包交给父级间距布局：组合期只挂闭包不读值，测量期才读进度
        DisposableEffect(pressHolder, dampedDragAnimation) {
            pressHolder.provider = { dampedDragAnimation.pressProgress }
            onDispose { pressHolder.provider = null }
        }

        // 外部选中变化（点 tab / 横滑翻页）→ 只同步滑块目标
        LaunchedEffect(count) {
            snapshotFlow { latestSelected }
                .collectLatest { index -> currentIndex = index.coerceIn(0, maxIndex) }
        }
        // 拖动落点 / 选中变化 → 滑块弹性滑到目标并回调 onSelect
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    val page = latestItems.getOrNull(index)
                    if (page != null && page != latestSelectedPage) {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelect(page)
                    }
                }
        }

        val pressProgress: () -> Float = remember(dampedDragAnimation) {
            { dampedDragAnimation.pressProgress }
        }
        // 底栏（副本与可见栏共用）：按压时整块放大 1 + 12dp / 栏宽（视觉回弹）。
        // 融球只看布局几何、忽略这里的缩放；真正让间隙收紧的是父级 Spacer 随按压从 10dp 收到 0dp
        val barLayerBlock: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit =
            remember(dampedDragAnimation) {
                {
                    val progress = dampedDragAnimation.pressProgress
                    val scale = lerp(1f, 1f + 12.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                    scaleX = scale
                    scaleY = scale
                }
            }
        // 与新建圆钮同一套投影（浅 / 深色一致），融球时由库按并集场统一扣出，外观不会一半有影一半没有
        val barShadow: () -> Shadow? = remember(colors.isDark) {
            {
                Shadow(
                    radius = if (colors.isDark) 22.dp else 16.dp,
                    offset = DpOffset(0.dp, if (colors.isDark) 8.dp else 6.dp),
                    color = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f)
                )
            }
        }

        // ① 录制副本：与可见胶囊同位置同内容（玻璃 + 图标），供滑块透镜采样；
        //    被可见胶囊完全盖住，用户看不到它。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = panelOffset }
                .layerBackdrop(tabsBackdrop, alwaysRecord = true)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = shapeBlock,
                        effects = barEffects,
                        shadow = null,
                        layerBlock = barLayerBlock,
                    )
            )
            NavTabsRow(
                items = items,
                selected = selected,
                slotWidth = slotWidth,
                endInset = endInset,
                pressScale = pressProgress,
                animateSelection = false,
                onSelect = onSelect,
            )
        }

        // ② 可见胶囊：玻璃按压时微微放大，图标保持图标层自己的缩放；
        //    开启 melt 与右侧新建圆钮同组融球：按住/拖动时间距收到 0dp，两滴玻璃融出颈部
        Row(
            modifier = Modifier
                .fillMaxSize()
                .glassTransform { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = shapeBlock,
                    effects = barEffects,
                    shadow = barShadow,
                    layerBlock = barLayerBlock,
                    melt = true,
                )
                .padding(horizontal = endInset),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { page ->
                val (icon, label) = pageMeta(page)
                val isSelected = page == selected
                NavItem(
                    label = label,
                    icon = icon,
                    selected = isSelected,
                    slotWidth = slotWidth,
                    barPressScale = pressProgress,
                    onClick = { if (!isSelected) onSelect(page) }
                )
            }
        }

        // ③ 选中滑块：采样 combined(内容, 底栏副本)，按压时跑液态透镜 + 色散
        val sliderModifier = Modifier
            .offset(y = endInset)
            .graphicsLayer {
                translationX = endInsetPx + dampedDragAnimation.value * slotPx + panelOffset
            }
            .then(dampedDragAnimation.modifier)
            .drawBackdrop(
                backdrop = sliderBackdrop,
                shape = shapeBlock,
                effects = {
                    val progress = dampedDragAnimation.pressProgress
                    liquidLens(
                        key = LIQUID_SLIDER_LENS_KEY,
                        heightPx = 10f * density.density * progress,
                        amountPx = 14f * density.density * progress,
                        dispersion = progress,
                    )
                },
                shadow = {
                    val progress = dampedDragAnimation.pressProgress
                    if (progress > 0.001f) {
                        Shadow(
                            radius = 14.dp,
                            offset = DpOffset(0.dp, 4.dp),
                            color = Color.Black.copy(alpha = 0.16f * progress),
                        )
                    } else null
                },
                layerBlock = {
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                    val velocity = dampedDragAnimation.velocity / 10f
                    scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                    scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                },
                onDrawSurface = {
                    val progress = dampedDragAnimation.pressProgress
                    drawRect(
                        if (!colors.isDark) Color.Black.copy(alpha = 0.06f)
                        else Color.White.copy(alpha = 0.10f),
                        alpha = 1f - progress,
                    )
                    drawRect(Color.Black.copy(alpha = 0.03f * progress))
                },
            )
            // 滑块描边：浅色模式白色描边，只在长按 / 拖动（pressProgress > 0）时出现
            .sliderBorder(
                width = 1.2.dp,
                color = if (!colors.isDark) Color.White else Color.Gray,
                progress = pressProgress,
                shape = ContinuousCapsule(),
            )
            .size(width = slotWidth, height = sliderHeight)

        Box(sliderModifier)
    }
}

/**
 * 底栏图标行（副本与可见胶囊共用同一套几何）：图标与文字由「未选中 55% → 选中 92%」连续变化；
 * 按住滑块时整行随底栏一起放大到 1.2×（参考 LocalLiquidBottomTabScale）。
 */
@Composable
private fun NavTabsRow(
    items: List<String>,
    selected: String,
    slotWidth: Dp,
    endInset: Dp,
    pressScale: () -> Float,
    animateSelection: Boolean,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = endInset),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { page ->
            val (icon, label) = pageMeta(page)
            NavItem(
                label = label,
                icon = icon,
                selected = page == selected,
                slotWidth = slotWidth,
                barPressScale = pressScale,
                animateSelection = animateSelection,
                onClick = { onSelect(page) }
            )
        }
    }
}

/**
 * 菜单栏云母回退（无采样源 / 降低透明度 / 高对比度 / Android 12 以下）：
 * 与 v1.4.0 一致 —— 静态实色胶囊 + 半透明白色滑块 + 原拖动手势。
 */
@Composable
private fun MicaNavPill(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    hapticEnabled: Boolean,
    barHeight: Dp
) {
    val colors = LocalShuangxuColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val selectedIndex = items.indexOf(selected).coerceIn(0, (items.lastIndex).coerceAtLeast(0))

    AppleGlassSurface(
        modifier = Modifier
            .fillMaxSize()
            .height(barHeight),
        radius = 28.dp,
        glowEnabled = true,
        backdrop = null,
        capsule = true,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val count = items.size.coerceAtLeast(1)
            val endInset = 4.dp
            val slotWidth = ((maxWidth - endInset * 2) / count).coerceAtLeast(44.dp)
            val pillHeight = 48.dp
            val pillTop = (barHeight - pillHeight) / 2

            val slotPx = with(density) { slotWidth.toPx() }
            val endInsetPx = with(density) { endInset.toPx() }
            val pillHeightPx = with(density) { pillHeight.toPx() }
            val pillTopPx = with(density) { pillTop.toPx() }
            val barWidthPx = with(density) { maxWidth.toPx() }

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
                    // miuix `GlassMotion.navIndicator`：选中指示器落位（0.7 / 0.4s）
                    basePos.animateTo(
                        targetValue = selectedIndex * slotPx,
                        animationSpec = if (reduceMotion) snap() else MiuixMotion.navIndicator()
                    )
                }
            }

            val lift by animateFloatAsState(
                targetValue = if (dragging) 1.04f else 1f,
                animationSpec = if (dragging) MiuixMotion.pressDown() else MiuixMotion.pressUp(),
                label = "miuix-nav-pill-lift"
            )
            val pillPulse = remember { Animatable(1f) }
            LaunchedEffect(selectedIndex) {
                if (reduceMotion) {
                    pillPulse.snapTo(1f)
                } else {
                    pillPulse.snapTo(1.06f)
                    pillPulse.animateTo(
                        targetValue = 1f,
                        animationSpec = MiuixMotion.default()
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
                            val pillLeft = endInsetPx + basePos.value + dragX
                            val onPill = down.position.x in pillLeft..(pillLeft + slotPx) &&
                                down.position.y in pillTopPx..(pillTopPx + pillHeightPx)
                            if (!onPill) return@awaitEachGesture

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
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (endInsetPx + basePos.value + dragX).roundToInt(),
                                y = pillTop.roundToPx()
                            )
                        }
                        .size(width = slotWidth, height = pillHeight)
                        .graphicsLayer {
                            scaleX = lift * pillPulse.value
                            scaleY = lift * pillPulse.value
                        }
                        .clip(NexioCornerShape(pillHeight / 2))
                        .background(
                            Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.38f),
                            NexioCornerShape(pillHeight / 2)
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = if (colors.isDark) 0.20f else 0.70f),
                            NexioCornerShape(pillHeight / 2)
                        )
                )

                NavTabsRow(
                    items = items,
                    selected = selected,
                    slotWidth = slotWidth,
                    endInset = endInset,
                    pressScale = { 1f },
                    animateSelection = true,
                    onSelect = onSelect,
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
    barPressScale: () -> Float,
    onClick: () -> Unit,
    animateSelection: Boolean = true,
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    // miuix pressDown / pressUp 按压缩放
    val pressScale = com.shuangxu.todo.ui.theme.rememberNexioPressScale(
        interactionSource = interaction,
        pressedScale = 0.94f
    )

    // miuix `GlassMotion.navContent`（150ms）：选中经过时图标 / 文字的 tint 与放大连续过渡
    val selectProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduceMotion || !animateSelection) snap()
        else MiuixMotion.navContent(),
        label = "miuix-nav-item-select"
    )
    val glyph = colors.textPrimary
    val glyphAlpha = 0.55f + (0.92f - 0.55f) * selectProgress
    val iconScale = 0.94f + 0.06f * selectProgress

    Column(
        modifier = Modifier
            .width(slotWidth)
            .fillMaxHeight()
            .graphicsLayer {
                // 条目自身按压 0.94，叠加底栏按压时的整排放大（1 → 1.2，参考 LocalLiquidBottomTabScale）
                val scale = pressScale * lerp(1f, 1.2f, barPressScale())
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(NexioCapsuleShape),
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
            style = NexioTheme.textStyles.footnote2,
            fontWeight = FontWeight.Medium,
            color = glyph.copy(alpha = glyphAlpha)
        )
    }
}

/**
 * 只能在绘制期读进度的描边：静态 alpha 的 `Modifier.border` 没法跟着按压渐显（参考 sliderBorder）。
 */
private fun Modifier.sliderBorder(
    width: Dp,
    color: Color,
    progress: () -> Float,
    shape: Shape,
): Modifier = drawWithContent {
    drawContent()
    val alpha = 0.5f * progress()
    if (alpha <= 0.001f) return@drawWithContent
    val path = when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }
    drawPath(path, color = color, alpha = alpha, style = Stroke(width.toPx()))
}
