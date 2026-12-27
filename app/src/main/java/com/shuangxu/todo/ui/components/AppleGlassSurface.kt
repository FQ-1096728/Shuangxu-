package com.shuangxu.todo.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.shadow.Shadow
import com.haooz.softglass.glass.BarFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.GlassFill
import com.haooz.softglass.glass.GlassTone
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.shuangxu.todo.ui.glass.isLiveGlassSupported
import com.shuangxu.todo.ui.glass.rememberChromeGlassStyle
import com.shuangxu.todo.ui.glass.rememberLiveGlassEffects
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioPalette

/**
 * 功能层柔光玻璃表面（底部导航胶囊、添加圆钮、顶栏按钮、长按浮窗等浮动操作层）。
 *
 * 渲染路径与参考项目 NexioSchedule 完全一致 —— 直接使用 SoftGlass 引擎：
 * 1. [backdrop] 非空且系统支持 RenderEffect（Android 12+）、未开启「降低透明度 / 高对比度」时，
 *    走 `drawBackdrop`：按连续圆角（G2）裁剪，采样层实时高斯模糊（6dp）+ AGSL 实时着色器
 *    （倒角折射、方向光与边缘高光、压暗与调色），投影由库自己按同一轮廓绘制；
 * 2. 没有采样源（设置页搜索胶囊、笔记页新建按钮）或系统不支持时，退回静态云母实色底
 *    （浅 #F8F8FA / 深 #242424 + 柔光 + 细磨砂 + 内发光 + 描边）。
 *
 * 内容层（图标、文字、选中胶囊）画在玻璃之上，保持锐利。
 */
@Composable
fun AppleGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    glowEnabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    backdrop: GlassBackdrop? = null,
    blurRadius: Dp = 6.dp,
    /** AGSL 程序缓存键：不同尺寸 / 样式的控件必须传不同 key，否则 uniform 会互相覆盖。 */
    shaderKey: String = "shuangxu_glass_surface",
    /** true = 连续胶囊（圆形 / 椭圆按钮）；false = 按 [radius] 的连续圆角矩形。 */
    capsule: Boolean = false,
    /** 是否加入柔光融球组：与相邻玻璃（导航胶囊 ↔ 新建圆钮）间隙小于 reach 时融成一体。 */
    melt: Boolean = false,
    tone: GlassTone = BrightLargeTone,
    fill: GlassFill = BarFill,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val highContrast = LocalHighContrast.current
    val reduceTransparency = LocalReduceTransparency.current
    val scale = LocalGlassScale.current

    // 实时玻璃：需要采样源、Android 12+ RenderEffect，且未开降低透明度 / 高对比度
    val glassActive = backdrop != null &&
        isLiveGlassSupported() &&
        !reduceTransparency && !highContrast

    // 按压反馈：miuix `GlassMotion.pressDown / pressUp`（0.99 / 0.15s → 0.99 / 0.30s）
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressScale = com.shuangxu.todo.ui.theme.rememberNexioPressScale(
        interactionSource = source,
        pressedScale = 0.96f
    )

    // ① 有采样源且实时玻璃可用时，统一走 SoftGlass `drawBackdrop`（与导航胶囊同一条材质链，
    //    外观保持一致，并可开启 melt 融球）。不再在这里分流到框架玻璃，否则导航栏与圆钮会两种材质。
    if (glassActive) {
        val activeBackdrop = backdrop!!
        // 形状只由半径决定：胶囊用 50% 连续圆角，其余用连续圆角矩形（G2 场）
        val shape: Shape = remember(radius, capsule) {
            if (capsule) ContinuousCapsule() else ContinuousRoundedRectangle(radius)
        }
        // drawBackdrop 按引用比较 shape / effects / shadow / layerBlock：必须 remember
        val shapeBlock: () -> Shape = remember(shape) { { shape } }
        val style = rememberChromeGlassStyle(colors.isDark, tone = tone, fill = fill)
        val radiusPx = if (capsule) null else with(LocalDensity.current) { radius.toPx() }
        val effects = rememberLiveGlassEffects(
            style = style,
            key = shaderKey,
            blurRadius = blurRadius,
            radiusPx = radiusPx
        )
        val shadowBlock: () -> Shadow? = remember(glowEnabled, colors.isDark) {
            if (glowEnabled) {
                {
                    Shadow(
                        radius = if (colors.isDark) 22.dp else 16.dp,
                        offset = DpOffset(0.dp, if (colors.isDark) 8.dp else 6.dp),
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f)
                    )
                }
            } else {
                { null }
            }
        }
        val layerBlock: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit =
            remember(pressScale) {
                {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
        Box(
            modifier = modifier.drawBackdrop(
                backdrop = activeBackdrop,
                shape = shapeBlock,
                effects = effects,
                shadow = shadowBlock,
                layerBlock = layerBlock,
                melt = melt,
            ),
            content = content
        )
        return
    }

    // ② 无采样源或系统不支持实时玻璃（Android 12 以下 / 降低透明度 / 高对比度）时，
    //    再尝试 HYPEROS_GLASS.md 的框架柔光玻璃（真实 View，系统绘制材质）；
    //    方法不存在（非小米 / 旧系统）时落到 ③ 云母实色。
    val platformGlass = remember { com.shuangxu.todo.ui.glass.HyperOSGlass.isAvailable() }
    if (platformGlass && !reduceTransparency && !highContrast) {
        val density = LocalDensity.current
        val radiusPx = with(density) { if (capsule) 0f else radius.toPx() }
        com.shuangxu.todo.ui.glass.HyperOSGlassHost(
            modifier = modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(
                    if (glowEnabled) {
                        Modifier.shadow(
                            elevation = shadowElevation(if (colors.isDark) 22.dp else 16.dp, scale),
                            shape = NexioCornerShape(radius),
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f)
                        )
                    } else Modifier
                ),
            cornerRadiusPx = radiusPx,
            capsule = capsule,
            content = content
        )
        return
    }

    // ---- 回退：静态云母 / 高对比度实色（无采样源或系统不支持 RenderEffect） ----
    val shape = NexioCornerShape(radius)
    val surfaceTint = when {
        highContrast && colors.isDark -> Color.Black
        highContrast -> Color.White
        colors.isDark -> NexioPalette.GlassSurfaceDark
        else -> NexioPalette.GlassSurfaceLight
    }
    val hairline = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.07f)
    val innerGlowAlpha = if (colors.isDark) 0.26f else 0.95f
    val sheenAlpha = if (colors.isDark) 0.12f else 0.30f

    val elevation = if (colors.isDark) 22.dp else 16.dp
    val shadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.20f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (glowEnabled && !highContrast) {
                    Modifier.shadow(
                        elevation = shadowElevation(elevation, scale),
                        shape = shape,
                        clip = false,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                } else Modifier
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (highContrast) {
                            Modifier.background(surfaceTint, shape)
                        } else {
                            Modifier.drawWithCache {
                                val grainBrush = ShaderBrush(
                                    ImageShader(MicaGrain.bitmap(), TileMode.Repeated, TileMode.Repeated)
                                )
                                val radiusPx = radius.toPx()
                                val glowDepth = 10.dp.toPx()
                                val glowLayers = 16
                                val sheen = Brush.linearGradient(
                                    0f to Color.White.copy(alpha = sheenAlpha),
                                    0.42f to Color.Transparent,
                                    0.78f to Color.White.copy(alpha = sheenAlpha * 0.16f),
                                    1f to Color.White.copy(alpha = sheenAlpha * 0.34f),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                                onDrawBehind {
                                    drawRect(surfaceTint)
                                    drawRect(brush = sheen)
                                    drawRect(grainBrush)
                                    for (i in 0 until glowLayers) {
                                        val t = i / (glowLayers - 1f)
                                        val inset = glowDepth * t
                                        val alpha = innerGlowAlpha * (1f - t) * (1f - t)
                                        if (alpha <= 0.002f) continue
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = alpha),
                                            topLeft = Offset(inset, inset),
                                            size = Size(
                                                (size.width - inset * 2).coerceAtLeast(0f),
                                                (size.height - inset * 2).coerceAtLeast(0f)
                                            ),
                                            cornerRadius = CornerRadius((radiusPx - inset).coerceAtLeast(0f)),
                                            style = Stroke(width = glowDepth / glowLayers + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    .border(
                        width = if (highContrast) 1.5.dp else 1.dp,
                        color = if (highContrast) {
                            if (colors.isDark) Color.White else Color.Black
                        } else hairline,
                        shape = shape
                    )
            )
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

/**
 * 细磨砂颗粒贴图：一次性生成的 128×128 程序化均匀微噪，平铺使用。
 * 黑白低透明细颗粒（各 1–6% 透明），模拟磨砂表面的细腻砂感，不抢内容。
 */
private object MicaGrain {
    @Volatile
    private var cache: ImageBitmap? = null

    fun bitmap(): ImageBitmap {
        cache?.let { return it }
        val size = 128
        val rnd = java.util.Random(0x5A17C0DEL)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val a = rnd.nextInt(6) + 1
            pixels[i] = (a shl 24) or if (rnd.nextBoolean()) 0x00FFFFFF else 0x00000000
        }
        val bmp = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return bmp.asImageBitmap().also { cache = it }
    }
}
