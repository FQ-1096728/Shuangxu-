package com.shuangxu.todo.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.TAU
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 霜序动效语汇 —— 全部取自参考项目 compose-miuix-ui/miuix 的公开动效实现，
 * 不使用通用 Material / iOS 风格曲线。
 *
 * 与 miuix 源码的对应关系（便于日后对照升级）：
 * - [folmeSpring]：`miuix/anim/MiuixEasing.kt` 的 Folme 弹簧（damping + response）；
 * - [DecelerateEasing] / [AccelerateEasing] / [SinOutEasing]：`miuix/anim` 下各 Easing 源码；
 * - [MiuixMotion]：`miuix/glass/GlassMotion.kt` + `PressFeedback.kt` + `basic/Switch.kt` + `basic/Slider.kt`；
 * - [MiuixDialogMotion]：`miuix/layout/DialogMotion.kt`（`DialogMotion.Default`）；
 * - [MiuixSheetMotion]：`miuix/layout/SheetMotion.kt`（`SheetMotion.Default`）；
 * - [MiuixPopupMotion]：`miuix/basic/ListPopup.kt`（`ListPopupDefaults` + `ListPopupContentImpl`）；
 * - [MiuixNavMotion]：`miuix-nav` 的 `NavDriverSpec` / `NavSettleEasing` / `NavTransitions` / `TopAppBar`。
 */
fun <T> folmeSpring(
    damping: Float,
    response: Float,
    visibilityThreshold: T? = null
): SpringSpec<T> {
    require(response > 0f) { "folmeSpring response must be > 0, was $response" }
    val angularFrequency = TAU / response
    return spring(
        dampingRatio = damping,
        stiffness = (angularFrequency * angularFrequency).toFloat(),
        visibilityThreshold = visibilityThreshold
    )
}

/** `miuix/anim/DecelerateEasing.kt`：y = 1 - (1 - x)^(2f)。 */
class DecelerateEasing(private val factor: Float = 1.0f) : Easing {
    override fun transform(fraction: Float): Float = if (factor == 1.0f) {
        1.0f - (1.0f - fraction) * (1.0f - fraction)
    } else {
        1.0f - (1.0f - fraction).pow(2 * factor)
    }
}

/** `miuix/anim/AccelerateEasing.kt`：y = x^(2f)。 */
class AccelerateEasing(private val factor: Float = 1.0f) : Easing {
    override fun transform(fraction: Float): Float = if (factor == 1.0f) {
        fraction * fraction
    } else {
        fraction.pow(2 * factor)
    }
}

/** `miuix/anim/SinOutEasing.kt`。 */
val SinOutEasing: Easing = Easing { fraction ->
    sin((fraction * kotlin.math.PI / 2).toFloat()).toFloat()
}

/**
 * 玻璃表面、导航、开关、开关滑杆共用的 miuix 弹簧（对应 `GlassMotion` 命名）。
 */
object MiuixMotion {
    /** 被按下的表面（`GlassMotion.pressDown`）。 */
    fun <T> pressDown(): SpringSpec<T> = folmeSpring(damping = 0.99f, response = 0.15f)

    /** 松开后的回弹（`GlassMotion.pressUp`）。 */
    fun <T> pressUp(): SpringSpec<T> = folmeSpring(damping = 0.99f, response = 0.3f)

    /** `PressFeedback.SinkFeedback`：按压下沉。 */
    fun <T> sinkFeedback(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 600f)

    /** 导航选中指示器前缘（`GlassMotion.navIndicator`）。 */
    fun <T> navIndicator(): SpringSpec<T> = folmeSpring(damping = 0.7f, response = 0.4f)

    /** 导航选中指示器后缘，拖动时产生拉伸（`GlassMotion.navIndicatorTrail`）。 */
    fun <T> navIndicatorTrail(): SpringSpec<T> = folmeSpring(damping = 0.75f, response = 0.5f)

    /** 导航拖拽跟手（`GlassMotion.navDragFollow`）。 */
    fun <T> navDragFollow(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.15f)

    /** 导航栏显隐（`GlassMotion.navShowHide`）。 */
    fun <T> navShowHide(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.3f)

    /** 分段指示器 / 通用控件默认弹簧（`GlassMotion.default`）。 */
    fun <T> default(): SpringSpec<T> = folmeSpring(damping = 0.95f, response = 0.35f)

    /** 指示器填充进入按压（`GlassMotion.navPressEnter`）。 */
    fun <T> navPressEnter(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.2f)

    /** 指示器填充离开按压（`GlassMotion.navPressExit`）。 */
    fun <T> navPressExit(): SpringSpec<T> = folmeSpring(damping = 0.95f, response = 0.35f)

    /** 导航栏内容着色 / 亮度过渡曲线（`GlassMotion.navContent`：150ms）。 */
    val NavContentEasing: Easing = CubicBezierEasing(0.33f, 0f, 0.67f, 1f)

    fun <T> navContent(): TweenSpec<T> = tween(durationMillis = 150, easing = NavContentEasing)

    /** 玻璃浮层透明度的进 / 出（`GlassMotion.fadeIn / fadeOut`）。 */
    val OverlayFadeIn: TweenSpec<Float> = tween(durationMillis = 80, easing = LinearEasing)
    val OverlayFadeOut: TweenSpec<Float> = tween(durationMillis = 150, easing = LinearEasing)

    /** miuix `Switch`：thumb 位移 / thumb 缩放 / 轨道颜色三条弹簧。 */
    fun switchThumbPosition(): SpringSpec<Float> =
        folmeSpring(damping = 0.6f, response = 0.346f, visibilityThreshold = 0.001f)

    fun switchThumbScale(): SpringSpec<Float> =
        spring(dampingRatio = 0.6f, stiffness = 987f, visibilityThreshold = 0.001f)

    fun switchTrackColor(): SpringSpec<Float> =
        spring(dampingRatio = 0.99f, stiffness = 438.6f)

    /** miuix `Slider`：拖拽中 / 落位两条弹簧。 */
    fun sliderDragging(): SpringSpec<Float> =
        spring(dampingRatio = 0.9f, stiffness = 1755f, visibilityThreshold = 0.0001f)

    fun sliderSettling(): SpringSpec<Float> =
        spring(dampingRatio = 0.96f, stiffness = 322f, visibilityThreshold = 0.0001f)

    /** 出现类表面缩放（`GlassMotion.scaleIn`）。 */
    fun <T> scaleIn(): SpringSpec<T> = folmeSpring(damping = 0.6f, response = 0.35f)

    /**
     * miuix `GlassMotion.transformBounds(entering = true)`：
     * 面板从锚点控件（按钮）的矩形长成自身矩形时的尺寸弹簧（0.8 / 0.4s）。
     */
    fun <T> transformBounds(): SpringSpec<T> = folmeSpring(damping = 0.8f, response = 0.4f)

    /**
     * miuix `GlassMotion.transformCenter(entering = true)`：
     * 面板中心比尺寸更快就位（0.8 / 0.25s），与 [transformBounds] 叠成先滑向目标再撑开的弧线。
     */
    fun <T> transformCenter(): SpringSpec<T> = folmeSpring(damping = 0.8f, response = 0.25f)

    /**
     * miuix `GlassMotion.TRANSFORM_MATERIAL_MS / TRANSFORM_MATERIAL_DELAY_MS`：
     * 锚点按钮内容 80ms 线性淡出；面板内容延迟 50ms 后 80ms 线性淡入。
     */
    const val TransformIconFadeMillis: Int = 80
    const val TransformContentFadeMillis: Int = 80
    const val TransformContentDelayMillis: Int = 50

    const val PressScaleMin: Float = 0.9f
}

/**
 * miuix `DialogMotion.Default`（`miuix/layout/DialogMotion.kt`）：
 * 居中对话框 0.82/0.3s 弹簧放大淡入，200ms 减速曲线退场，遮罩 300/350ms。
 */
object MiuixDialogMotion {
    fun enter(): SpringSpec<Float> = folmeSpring(damping = 0.82f, response = 0.3f, visibilityThreshold = 0.001f)

    /** 退场放柔放缓：260ms、减速指数降到 1.2，收拢不再突兀。 */
    val exit: TweenSpec<Float> = tween(durationMillis = 260, easing = DecelerateEasing(1.2f))
    val dimEnter: TweenSpec<Float> = tween(durationMillis = 300, easing = DecelerateEasing(1.5f))
    val dimExit: TweenSpec<Float> = tween(durationMillis = 350, easing = DecelerateEasing(1.5f))

    /** `centeredDialogStartScale`：长边每超过 60px 收缩一点，最小 0.8。 */
    fun centeredStartScale(longerSidePx: Float): Float =
        if (longerSidePx <= 0f) 0.8f else maxOf(0.8f, 1f - 60f / longerSidePx)
}

/**
 * miuix `SheetMotion.Default`（`miuix/layout/SheetMotion.kt`）：
 * 底部面板整块自屏幕底部（整屏高度）滑入，0.9/0.38s 弹簧带极轻微过冲；拖拽落位 0.85/0.4s。
 */
object MiuixSheetMotion {
    val slide: SpringSpec<Float> =
        folmeSpring(damping = 0.9f, response = 0.38f, visibilityThreshold = 0.00005f)

    /**
     * 返回 / 取消时滑回底部：临界阻尼、响应更长（1.0 / 0.48s），
     * 比进入更柔更慢，回弹为零，落位后直接交给父层卸载（实测时长约 705ms）。
     */
    val slideOut: SpringSpec<Float> =
        folmeSpring(damping = 1.0f, response = 0.48f, visibilityThreshold = 0.001f)

    fun <T> settle(): SpringSpec<T> = folmeSpring(damping = 0.85f, response = 0.4f)

    val dimEnter: TweenSpec<Float> = tween(durationMillis = 300, easing = DecelerateEasing(1.5f))
    val dimExit: TweenSpec<Float> = tween(durationMillis = 250, easing = DecelerateEasing(1.5f))

    /** 抓取横条按压 / 松手（`BottomSheetContentLayout` 的手柄 tween）。 */
    val handlePress: TweenSpec<Float> = tween(durationMillis = 100)
    val handleRelease: TweenSpec<Float> = tween(durationMillis = 150)

    /** 默认 Sheet 的位移：整屏容器高度 × (1 - 进度)。 */
    fun slideOffset(progress: Float, containerHeightPx: Float): Float =
        containerHeightPx * (1f - progress)
}

/**
 * 「新建按钮液化」过渡（新建页）—— 由 miuix `GlassMotion` 的 folme 弹簧语汇延展而来：
 * 新建圆钮像一滴水一样撑开，整个放大 / 收回过程始终保持圆形（正圆 → 圆角胶囊 / 跑道形，不出现方形四角），
 * 长满整张面板后才把圆角收成面板轮廓；落位时有极轻的鼓胀回弹，内容在接近面板大小时渐显并轻微等比落位。
 */
object MiuixLiquidCardMotion {
    /**
     * 液化展开：阻尼 0.84 / 响应 0.46s ——
     * 圆形按钮圆润地撑满面板（[GrowEnd] 之前），随后收成面板圆角，落位过冲压在 1% 以内。
     */
    val Expand: SpringSpec<Float> =
        folmeSpring(damping = 0.84f, response = 0.46f, visibilityThreshold = 0.001f)

    /**
     * 返回（面板缩回圆钮）：临界阻尼、响应 0.46s ——
     * 没有过冲也不再越过 0 来回振荡尾巴；收拢比展开更慢更柔和，
     * 结束阈值取 0.02（此时卡片早已淡尽、背景模糊也已归零），不在不可见的尾巴上干等。
     */
    val Collapse: SpringSpec<Float> =
        folmeSpring(damping = 1.0f, response = 0.46f, visibilityThreshold = 0.02f)

    /** 圆润长大阶段终点：到该进度时外接矩形已长满整张面板（此前圆角始终 = 短边一半：正圆 / 胶囊）。 */
    const val GrowEnd: Float = 0.84f

    /** 铺满后圆角从「全圆」收成面板圆角的起点（等于 [GrowEnd]，只在面板已就位后发生，不会在半空出现四角）。 */
    const val CornerSettleStart: Float = 0.84f

    /** 长大过程中四条边中段向外鼓出的幅度（相对当前短边），给圆滴一点液态撑开感。 */
    const val GrowBulge: Float = 0.022f

    /** 落位过冲区间（进度 > 1 的弹簧尾巴）与对应的轻微鼓胀回弹幅度。 */
    const val SettleOvershoot: Float = 0.012f
    const val SettleBulge: Float = 0.015f

    /** 内容渐显区间（映射自主进度，关闭时按同一进度反向淡出）：面板铺满前后再显字。 */
    const val ContentFadeStart: Float = 0.72f
    const val ContentFadeEnd: Float = 0.96f

    /** 内容落位的起始等比缩放。 */
    const val ContentStartScale: Float = 0.97f

    /** 遮罩渐暗与背景模糊的进度区间（展开 / 返回共用，保证背景与卡片同步）。 */
    const val DimStart: Float = 0.28f
    const val DimEnd: Float = 0.86f
    const val BackdropBlurStart: Float = 0.22f
    const val BackdropBlurEnd: Float = 0.92f

    /** 宽屏强调色圆钮的起始底色 → 面板底色的过渡区间。 */
    const val SurfaceFadeStart: Float = 0.06f
    const val SurfaceFadeEnd: Float = 0.58f

    /** 起始画在圆钮中心的加号：液化膨大过程中淡出。 */
    const val GlyphFadeStart: Float = 0.03f
    const val GlyphFadeEnd: Float = 0.30f
}

/**
 * miuix `ListPopupDefaults` + `ListPopupContentImpl`（`miuix/basic/ListPopup.kt`）：
 * 弹出面板 0.82/362.5 弹簧把缩放从 0.15 带到 1，内容 200ms 线性淡入、150ms 淡出，
 * 遮罩 300ms / 150ms 的 SinOut 曲线。
 */
object MiuixPopupMotion {
    val fraction: SpringSpec<Float> =
        spring(dampingRatio = 0.82f, stiffness = 362.5f, visibilityThreshold = 0.001f)

    val alphaIn: TweenSpec<Float> = tween(durationMillis = 200, easing = LinearEasing)
    val alphaOut: TweenSpec<Float> = tween(durationMillis = 150, easing = LinearEasing)

    val dimIn: TweenSpec<Float> = tween(durationMillis = 300, easing = SinOutEasing)
    val dimOut: TweenSpec<Float> = tween(durationMillis = 150, easing = SinOutEasing)

    /** 面板从 15% 尺寸弹出，落到 100%。 */
    fun scale(fraction: Float): Float = 0.15f + 0.85f * fraction

    /** 列表展开 / 箭头旋转共用的几何弹簧（`GlassMotion.popupMorph`）。 */
    fun <T> morph(): SpringSpec<T> = folmeSpring(damping = 0.82f, response = 0.33f)
}

/**
 * miuix 导航转场（`miuix-nav`）：
 * - 程序化 push / pop：500ms 的 `NavProgrammaticEasing`（把 0.8s / 0.95 的弹簧解算成缓动）；
 * - 被覆盖页面：向反方向视差 25% 宽度并轻微淡出（`NavTransitions.MiuixDefault`）；
 * - 手势落位：临界阻尼低刚度弹簧（`NavDriverSpec`）；
 * - TopAppBar 小标题进出：20dp 位移 + 透明度，1.0/0.3s 出现、1.0/0.15s 消失。
 */
object MiuixNavMotion {
    private class NavSettleEasing(response: Float, damping: Float) : Easing {
        private val r: Float
        private val w: Float
        private val c2: Float

        init {
            val omega = TAU / response
            val k = omega * omega
            val c = damping * 2.0 * TAU / response
            w = (sqrt(4.0 * k - c * c) / 2.0).toFloat()
            r = (-c / 2.0).toFloat()
            c2 = r / w
        }

        override fun transform(fraction: Float): Float {
            val t = fraction.toDouble()
            val decay = exp(r * t)
            return (decay * (-cos(w * t) + c2 * sin(w * t)) + 1.0).toFloat()
        }
    }

    val ProgrammaticEasing: Easing = NavSettleEasing(response = 0.8f, damping = 0.95f)

    const val ProgrammaticDurationMillis: Int = 500

    fun <T> programmaticTween(): TweenSpec<T> =
        tween(durationMillis = ProgrammaticDurationMillis, easing = ProgrammaticEasing)

    /** 手势松手落位：临界阻尼、低刚度，约 500ms（`NavDriverSpec`）。 */
    val settleSpring: SpringSpec<Float> =
        spring(dampingRatio = 1f, stiffness = 146f, visibilityThreshold = 0.0025f)

    /** `MiuixDefault` 被覆盖页面视差占屏宽比例。 */
    const val CoveredParallaxFraction: Float = 0.25f

    /** `MiuixDefault` 被覆盖页面透明度衰减。 */
    const val CoveredAlphaFalloff: Float = 0.1f

    /** 展开式页面转场起始缩放与移动圆角（`NavTransitions.Expansion`）。 */
    const val ExpandInitialScale: Float = 0.85f
    val ExpandCornerRadius: Dp = 28.dp

    /** TopAppBar 大 / 小标题切换的弹簧与位移。 */
    fun <T> titleShow(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.3f)
    fun <T> titleHide(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.15f)
    const val TitleOffsetDp: Float = 20f

    /** 展开 / 收起顶栏的弹簧（`GlassMotion.barExpand / barCollapse`）。 */
    fun <T> barExpand(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.3f)
    fun <T> barCollapse(): SpringSpec<T> = folmeSpring(damping = 1f, response = 0.15f)
}

/**
 * 展开 / 收起内容（设置展开项、卡片详情、日历展开、阶段展开等）统一走 miuix
 * `popupMorph` 几何弹簧 + 列表弹出面板的 200ms / 150ms 线性透明度，箭头与内容使用同一条弹簧。
 */
val MiuixMorphEnter: EnterTransition =
    expandVertically(
        animationSpec = folmeSpring<IntSize>(damping = 0.82f, response = 0.33f),
        expandFrom = Alignment.Top
    ) + fadeIn(animationSpec = MiuixPopupMotion.alphaIn)

val MiuixMorphExit: ExitTransition =
    shrinkVertically(
        animationSpec = folmeSpring<IntSize>(damping = 0.82f, response = 0.33f),
        shrinkTowards = Alignment.Top
    ) + fadeOut(animationSpec = MiuixPopupMotion.alphaOut)

fun miuixMorphEnter(reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) EnterTransition.None else MiuixMorphEnter

fun miuixMorphExit(reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) ExitTransition.None else MiuixMorphExit
