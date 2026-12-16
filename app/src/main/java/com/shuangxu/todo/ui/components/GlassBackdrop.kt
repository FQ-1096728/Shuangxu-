package com.shuangxu.todo.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shuangxu.todo.ui.theme.LocalGlassEnabled
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 页面背景（引入 Nexio 的壁纸采样 + AGSL 着色器渲染）：
 *
 * - 先铺主题纯色底（#F4F4F4 / #000000），保证任何设备都有正确的底色；
 * - 读取系统壁纸并缩成 48px 宽的小图（[WallpaperSampler]），作为着色器的采样源；
 * - Android 13+ 用 AGSL 运行时着色器（[NexioShaderRenderer]）渲染整屏背景：
 *   对壁纸做 9 点柔焦采样、按深浅色校正后与纯色底混合，再叠柔光、暗角与细颗粒；
 * - 柔光玻璃关闭时壁纸参与度只有 8%–10%，观感仍是「近纯色底」，只是带一点壁纸原生的色调；
 *   开启后参与度提到 55%–62%，壁纸以柔焦色彩铺满页面，托住半透明玻璃卡片；
 * - API < 33 着色器不可用时：把采样小图双线性拉伸铺满（本身就是强模糊）+ 叠色罩；
 * - 读不到壁纸（动态壁纸 / 系统限制）且开启柔光玻璃时，退回内置彩色光斑。
 */
@Composable
fun Modifier.glassPageBackdrop(base: Color): Modifier {
    val colors = LocalShuangxuColors.current
    val glass = LocalGlassEnabled.current
    val sample = rememberWallpaperSample()

    val amount = when {
        sample == null -> 0f
        glass -> if (colors.isDark) 0.55f else 0.62f
        else -> if (colors.isDark) 0.10f else 0.08f
    }

    val renderer = remember(sample, base, colors.accent, amount, colors.isDark) {
        if (sample != null && amount > 0f && Build.VERSION.SDK_INT >= 33) {
            NexioShaderRenderer(
                bitmap = sample.bitmap,
                base = base,
                accent = colors.accent,
                amount = amount,
                dark = colors.isDark
            ).takeIf { it.available }
        } else {
            null
        }
    }

    return this
        .background(base)
        .drawBehind {
            if (renderer != null) {
                renderer.draw(drawContext.canvas.nativeCanvas, size.width, size.height)
                return@drawBehind
            }
            if (sample != null && amount > 0f) {
                // 旧系统回退：小图直接放大（双线性过滤自带强模糊），再叠一层底色罩
                drawImage(
                    image = sample.image,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(
                        size.width.roundToInt().coerceAtLeast(1),
                        size.height.roundToInt().coerceAtLeast(1)
                    ),
                    alpha = amount.coerceIn(0f, 1f),
                    filterQuality = FilterQuality.Low
                )
                if (colors.isDark) {
                    drawRect(base.copy(alpha = 0.40f))
                }
                return@drawBehind
            }
            if (glass) drawAmbientBlobs(colors.isDark)
        }
}

/** 读壁纸采样：进页面先同步读缓存，IO 线程重新采样；回到前台时刷新（15 秒内不重复读） */
@Composable
private fun rememberWallpaperSample(): WallpaperSample? {
    val context = LocalContext.current
    var sample by remember { mutableStateOf(WallpaperSampler.peek()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        sample = WallpaperSampler.get(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { sample = WallpaperSampler.get(context, force = true) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return sample
}

/** 无壁纸且开启柔光玻璃时的内置光斑兜底（原来的纯色 + 彩斑方案） */
private fun DrawScope.drawAmbientBlobs(dark: Boolean) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val unit = maxOf(w, h)

    fun blob(color: Color, cx: Float, cy: Float, radiusFraction: Float, alpha: Float) {
        val center = Offset(cx * w, cy * h)
        val radius = radiusFraction * unit
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to color.copy(alpha = alpha),
                    0.45f to color.copy(alpha = alpha * 0.55f),
                    1f to color.copy(alpha = 0f)
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }

    if (dark) {
        blob(Color(0xFF2F5FB8), 0.08f, 0.10f, 0.78f, 0.50f)
        blob(Color(0xFF6B44C4), 0.96f, 0.22f, 0.68f, 0.36f)
        blob(Color(0xFF1F9E8A), 0.12f, 0.88f, 0.74f, 0.30f)
        blob(Color(0xFFC0663C), 0.92f, 0.84f, 0.62f, 0.22f)
    } else {
        blob(Color(0xFF8FB8FF), 0.06f, 0.08f, 0.82f, 0.62f)
        blob(Color(0xFFC9A8FF), 0.98f, 0.20f, 0.68f, 0.46f)
        blob(Color(0xFF9DEBD5), 0.10f, 0.90f, 0.76f, 0.48f)
        blob(Color(0xFFFFCBA8), 0.94f, 0.84f, 0.64f, 0.42f)
    }
}
