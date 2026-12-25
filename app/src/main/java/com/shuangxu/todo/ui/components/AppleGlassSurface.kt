package com.shuangxu.todo.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import kotlin.math.roundToInt

/**
 * 功能层柔光玻璃表面（底部导航胶囊、添加圆钮、动作菜单、设置页搜索胶囊等浮动操作层）。
 *
 * v1.4.1 起在具备真实背景采样（[backdrop] 非空）且系统支持 RenderEffect（Android 12+）、
 * 未开启「降低透明度 / 高对比度」时，走**实时柔光玻璃**路径：
 * 1. 底：把 [backdrop] 里录下的真实滚动内容按位置平移过来并实时高斯模糊（[backdropBlur]）；
 * 2. 面：半透明玻璃底（浅 #FBFBFD 58% / 深 #1C1C1E 55%）+ 128px 细磨砂微噪；
 * 3. 内侧发光：沿边缘向内的多层白色柔光；外侧阴影 + 单色发丝描边 + 按压缩放；
 * 4. 内容层（图标、文字、选中胶囊）保持锐利。
 *
 * 没有背景源（弹窗内、独立页面）或系统不支持时，退回 v1.3.9 的**纯色扁平云母**：
 * 实色底（浅 #F8F8FA / 深 #242424）+ 磨砂纹理 + 内发光 + 外阴影 + 描边。
 * 高对比度模式改为实色底 + 1.5dp 实线描边；系统「降低透明度」时保持完全不透明。
 *
 * 仅用于导航栏、添加按钮等功能层控件，不用于列表或卡片等内容层。
 */
@Composable
fun AppleGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    glowEnabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    backdrop: BackdropState? = null,
    blurRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val highContrast = LocalHighContrast.current
    val reduceTransparency = LocalReduceTransparency.current
    val shape = RoundedCornerShape(radius)
    val scale = LocalGlassScale.current

    // 实时背景模糊：需要背景采样源、Android 12+ RenderEffect，且未开启降低透明度 / 高对比度
    val blurActive = backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !reduceTransparency && !highContrast

    // 纯色云母底（无模糊回退）：不做任何渐变；浅色略压成冷灰白，内侧白光才看得出来
    // 有真实模糊时改为半透明玻璃底，让磨砂后的内容若隐若现
    val surfaceColor = when {
        blurActive && colors.isDark -> Color(0xFF1C1C1E).copy(alpha = 0.55f)
        blurActive -> Color(0xFFFBFBFD).copy(alpha = 0.58f)
        colors.isDark -> Color(0xFF242424)
        else -> Color(0xFFF8F8FA)
    }
    val hairline = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val innerGlowAlpha = if (colors.isDark) 0.30f else 0.85f

    // 按压反馈：pointer-down 即生效，临界阻尼收尾
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-press"
    )

    // 外侧阴影：比原来更明显，浅色柔灰 / 深色深黑
    val elevation = if (colors.isDark) 20.dp else 14.dp
    val shadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.18f)

    // 玻璃在根坐标系中的位置：背景模糊据此把源图层平移到玻璃正下方
    var glassPos by remember { mutableStateOf(IntOffset.Zero) }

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
            // 第 1 层：实时模糊的背景（仅柔光玻璃路径）
            if (blurActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .backdropBlur(
                            state = backdrop!!,
                            glassPos = { glassPos },
                            blurRadius = blurRadius
                        )
                )
            }

            // 第 2 层：玻璃底 + 磨砂 + 内发光 + 描边（叠在模糊背景之上、内容之下）
            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        val next = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                        if (glassPos != next) glassPos = next
                    }
                    .then(
                        if (highContrast) {
                            Modifier.background(if (colors.isDark) Color.Black else Color.White, shape)
                        } else {
                            Modifier.drawWithCache {
                                val grainBrush = ShaderBrush(
                                    ImageShader(MicaGrain.bitmap(), TileMode.Repeated, TileMode.Repeated)
                                )
                                val radiusPx = radius.toPx()
                                val glowDepth = 10.dp.toPx()
                                val glowLayers = 16
                                onDrawBehind {
                                    drawRect(surfaceColor)
                                    drawRect(grainBrush)
                                    // 内侧发光：沿边缘向内叠多层逐渐减弱、变淡的白色描边
                                    for (i in 0 until glowLayers) {
                                        val t = i / (glowLayers - 1f) // 0 贴边 → 1 内侧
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
            ) {
                Box(modifier = Modifier.fillMaxSize(), content = content)
            }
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
