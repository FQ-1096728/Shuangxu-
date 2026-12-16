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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 功能层云母质感表面（底部导航胶囊、添加圆钮、宽屏侧栏、动作菜单等浮动操作层）。
 *
 * v1.3.8 起放弃「实时背景模糊」——多轮实测在目标机型上 RenderEffect 模糊始终不生效
 * （无论是自建 GraphicsLayer 挂 BlurEffect 还是 Modifier.blur），于是改为 Windows Mica
 * 那类**云母质感**：不依赖系统模糊能力、所有机型与系统版本渲染完全一致的静态材质。
 *
 * 渲染层次（内容始终锐利）：
 * 1. 云母底色：接近不透明的高明度冷灰竖向渐变（浅 #FCFCFD→#EEF0F4 / 深 #2E2E33→#1E1E22），
 *    带一点页面色的半透明感，像一片薄云母覆在界面上；
 * 2. 左上柔光染色：浅色淡蓝 #DCE9FF / 深色主色 #277AF7 的低透明度径向光晕；
 * 3. 云母纹理：96px 程序化颗粒贴图平铺（亮暗细颗粒 + 少量高光云母片），
 *    绘制时缓存，无位图资源、无每帧分配；
 * 4. 顶部镜面高光 + 渐变发丝描边 + 按压缩放与轻投影；
 * 5. 内容层（图标、文字、选中胶囊）原样画在最上面。
 *
 * 高对比度模式改为实色底 + 1.5dp 实线描边；系统「降低透明度」时底色改为完全不透明。
 *
 * 仅用于导航栏、添加按钮等功能层控件，不用于列表或卡片等内容层。
 */
@Composable
fun AppleGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    glowEnabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val shape = RoundedCornerShape(radius)
    val scale = LocalGlassScale.current

    val solidFill = if (colors.isDark) Color(0xFF141416) else Color.White
    val baseTop = if (colors.isDark) Color(0xFF2E2E33) else Color(0xFFFCFCFD)
    val baseBottom = if (colors.isDark) Color(0xFF1E1E22) else Color(0xFFEEF0F4)
    val tint = if (colors.isDark) Color(0xFF277AF7).copy(alpha = 0.22f) else Color(0xFFDCE9FF).copy(alpha = 0.50f)
    val baseAlpha = if (reduceTransparency) 1f else 0.95f
    val sheenAlpha = if (colors.isDark) 0.10f else 0.55f

    val glassBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.34f else 0.95f),
            Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.36f),
            (if (colors.isDark) Color.White else Color.Black).copy(alpha = if (colors.isDark) 0.14f else 0.08f)
        )
    )

    // 按压反馈：pointer-down 即生效，临界阻尼收尾
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-press"
    )

    val elevation = if (colors.isDark) 14.dp else 8.dp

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
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow
                    )
                } else Modifier
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .then(
                    if (highContrast) {
                        Modifier.background(solidFill, shape)
                    } else {
                        Modifier.drawWithCache {
                            val grainBrush = ShaderBrush(
                                ImageShader(MicaGrain.bitmap(), TileMode.Repeated, TileMode.Repeated)
                            )
                            val baseBrush = Brush.verticalGradient(
                                listOf(
                                    baseTop.copy(alpha = baseAlpha),
                                    baseBottom.copy(alpha = baseAlpha)
                                )
                            )
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val tintBrush = Brush.radialGradient(
                                colors = listOf(tint, Color.Transparent),
                                center = Offset(w * 0.18f, h * 0.05f),
                                radius = w * 0.85f
                            )
                            val sheenBrush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = sheenAlpha),
                                0.32f to Color.Transparent
                            )
                            onDrawBehind {
                                drawRect(baseBrush)
                                drawRect(tintBrush)
                                drawRect(grainBrush)
                                drawRect(sheenBrush)
                            }
                        }
                    }
                )
                .border(
                    width = if (highContrast) 1.5.dp else 1.dp,
                    brush = if (highContrast) {
                        Brush.linearGradient(
                            listOf(
                                if (colors.isDark) Color.White else Color.Black,
                                if (colors.isDark) Color.White else Color.Black
                            )
                        )
                    } else glassBorder,
                    shape = shape
                )
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

/**
 * 云母颗粒贴图：一次性生成的 96×96 程序化纹理，平铺使用。
 * 混合少量暗颗粒（2–11% 黑）与亮颗粒（2–33% 白），模拟云母表面的细碎反光晶粒。
 */
private object MicaGrain {
    @Volatile
    private var cache: ImageBitmap? = null

    fun bitmap(): ImageBitmap {
        cache?.let { return it }
        val size = 96
        val rnd = java.util.Random(0x5A17C0DEL)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val roll = rnd.nextInt(100)
            pixels[i] = when {
                roll < 46 -> {
                    // 暗颗粒：低透明度黑
                    val a = rnd.nextInt(10) + 2
                    a shl 24
                }
                roll < 92 -> {
                    // 亮颗粒：低透明度白
                    val a = rnd.nextInt(14) + 2
                    (a shl 24) or 0x00FFFFFF
                }
                else -> {
                    // 少量云母片高光：更亮的白点
                    val a = rnd.nextInt(26) + 8
                    (a shl 24) or 0x00FFFFFF
                }
            }
        }
        val bmp = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return bmp.asImageBitmap().also { cache = it }
    }
}
