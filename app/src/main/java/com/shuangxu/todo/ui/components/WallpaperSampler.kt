package com.shuangxu.todo.ui.components

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 壁纸采样结果：
 * - [bitmap] 原始小图（48px 宽），交给 AGSL 着色器当输入纹理；
 * - [image] 同一张图的 Compose 位图，API < 33 的设备直接拉伸当柔焦底；
 * - [averageColor] 整张壁纸的平均色，调试与色调校正备用。
 */
class WallpaperSample(
    val bitmap: Bitmap,
    val averageColor: Int
) {
    val image: ImageBitmap by lazy { bitmap.asImageBitmap() }
}

/**
 * 壁纸采样器（对应 Nexio / softglass 的 wallpaper 采样金字塔的单级版本）。
 *
 * Nexio 会把壁纸烘成 7 级金字塔供 AGSL 着色器按像素采样；本应用只需要一层「重模糊」背景，
 * 所以直接把系统壁纸缩到 48px 宽——双线性放大本身就是强模糊，省掉整座金字塔的显存与耗时。
 *
 * 读取走 [WallpaperManager.getDrawable]：不需要额外权限；动态壁纸 / 系统限制读不到时返回 null，
 * 背景退回纯色。非 [BitmapDrawable] 的壁纸直接画进目标小位图，避免把整张原图读进内存。
 */
object WallpaperSampler {

    private const val SAMPLE_WIDTH = 48
    private const val CACHE_TTL_MS = 3 * 60 * 1000L
    private const val FORCE_THROTTLE_MS = 15 * 1000L

    @Volatile
    private var cache: WallpaperSample? = null

    @Volatile
    private var loadedAt = 0L

    /** 同步读内存缓存，首帧先用旧值避免闪烁 */
    fun peek(): WallpaperSample? = cache

    suspend fun get(context: Context, force: Boolean = false): WallpaperSample? =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cached = cache
            if (cached != null && now - loadedAt < if (force) FORCE_THROTTLE_MS else CACHE_TTL_MS) {
                return@withContext cached
            }
            val fresh = load(context.applicationContext)
            cache = fresh
            loadedAt = now
            fresh
        }

    private fun load(context: Context): WallpaperSample? {
        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return null
        val drawable: Drawable = runCatching { wm.drawable }.getOrNull()
            ?: runCatching { wm.fastDrawable }.getOrNull()
            ?: return null

        val iw = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
        val ih = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1920
        val height = (SAMPLE_WIDTH * ih / iw).coerceIn(16, 256)

        val scaled: Bitmap = runCatching {
            val bmpDrawable = drawable as? BitmapDrawable
            if (bmpDrawable?.bitmap != null) {
                Bitmap.createScaledBitmap(bmpDrawable.bitmap, SAMPLE_WIDTH, height, true)
            } else {
                Bitmap.createBitmap(SAMPLE_WIDTH, height, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, SAMPLE_WIDTH, height)
                    drawable.draw(canvas)
                }
            }
        }.getOrNull() ?: return null

        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0
        var y = 0
        while (y < scaled.height) {
            var x = 0
            while (x < scaled.width) {
                val p = scaled.getPixel(x, y)
                r += (p shr 16) and 0xFF
                g += (p shr 8) and 0xFF
                b += p and 0xFF
                count++
                x += 2
            }
            y += 2
        }
        if (count == 0) return null
        val avg = (0xFF shl 24) or
            (((r / count).toInt() and 0xFF) shl 16) or
            (((g / count).toInt() and 0xFF) shl 8) or
            ((b / count).toInt() and 0xFF)
        return WallpaperSample(scaled, avg)
    }
}
