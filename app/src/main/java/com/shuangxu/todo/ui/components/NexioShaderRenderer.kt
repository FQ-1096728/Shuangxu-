package com.shuangxu.todo.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.ui.graphics.Color

/**
 * Nexio softglass 背景的 AGSL 着色器渲染器（Android 13 / API 33+）。
 *
 * 与 Nexio 的做法一致：着色器只负责「着色」，输入是 [WallpaperSampler] 采到的壁纸小图。
 * 这里的 AGSL 程序做四件事：
 * 1. 对壁纸做 9 点帐篷采样（采样图仅 48px 宽，再叠一层多点采样得到大半径柔焦）；
 * 2. 深色模式把壁纸压暗去饱和，避免背景抢文字；
 * 3. 按 `amount` 与主题纯色底混合——`amount` 很小是「近纯色底」，开启柔光玻璃后是「壁纸透色」；
 * 4. 叠一层左上角柔光、轻暗角与细颗粒，消除大面积渐变在 OLED 上的色带。
 *
 * 着色器编译失败或设备不支持时 [available] 为 false，由调用方走位图拉伸 / 纯色回退。
 */
internal class NexioShaderRenderer(
    bitmap: Bitmap,
    base: Color,
    accent: Color,
    amount: Float,
    dark: Boolean
) {
    private val shader: RuntimeShader? = runCatching {
        RuntimeShader(AGSL_SOURCE).apply {
            setInputShader(
                "wallpaper",
                BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            )
            setFloatUniform("texSize", bitmap.width.toFloat(), bitmap.height.toFloat())
            setFloatUniform("baseColor", base.red, base.green, base.blue)
            setFloatUniform("accentColor", accent.red, accent.green, accent.blue)
            setFloatUniform("amount", amount.coerceIn(0f, 1f))
            setFloatUniform("darkness", if (dark) 1f else 0f)
        }
    }.getOrNull()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this@NexioShaderRenderer.shader?.let { setShader(it) }
    }

    val available: Boolean get() = shader != null

    fun draw(canvas: Canvas, width: Float, height: Float) {
        val s = shader ?: return
        if (width <= 0f || height <= 0f) return
        s.setFloatUniform("resolution", width, height)
        canvas.drawRect(0f, 0f, width, height, paint)
    }

    private companion object {
        const val AGSL_SOURCE = """
uniform shader wallpaper;
uniform float2 resolution;
uniform float2 texSize;
uniform float3 baseColor;
uniform float3 accentColor;
uniform float amount;
uniform float darkness;

float hash21(float2 p) {
    float2 q = fract(p * float2(123.34, 456.21));
    q += dot(q, q + 45.32);
    return fract(q.x * q.y);
}

half4 main(float2 fragCoord) {
    float2 res = max(resolution, float2(1.0, 1.0));
    float2 uv = clamp(fragCoord / res, float2(0.0, 0.0), float2(1.0, 1.0));
    float2 last = max(texSize - float2(1.0, 1.0), float2(0.0, 0.0));
    float2 tc = uv * last;
    float2 lo = float2(0.0, 0.0);

    float2 r = max(last * 0.035, float2(0.6, 0.6));
    half3 sum = wallpaper.eval(tc).rgb * 0.20;
    sum += wallpaper.eval(clamp(tc + float2(r.x, 0.0), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc - float2(r.x, 0.0), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc + float2(0.0, r.y), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc - float2(0.0, r.y), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc + float2(r.x, r.y), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc + float2(-r.x, r.y), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc + float2(r.x, -r.y), lo, last)).rgb * 0.10;
    sum += wallpaper.eval(clamp(tc + float2(-r.x, -r.y), lo, last)).rgb * 0.10;

    float3 wall = float3(sum);
    float luma = dot(wall, float3(0.299, 0.587, 0.114));
    float3 lumaColor = float3(luma, luma, luma);
    float3 muted = mix(lumaColor, wall, 0.68) * 0.34;
    float dk = clamp(darkness, 0.0, 1.0);
    wall = mix(wall, muted, dk);

    float a = clamp(amount, 0.0, 1.0);
    float3 col = mix(baseColor, wall, a);

    float2 gv = (uv - float2(0.16, 0.08)) * float2(1.0, 1.35);
    float glow = 1.0 - smoothstep(0.0, 1.0, clamp(length(gv), 0.0, 1.0));
    col += accentColor * (0.06 * a) * glow;
    col += wall * (0.08 * a) * glow;

    float2 vv = (uv - float2(0.5, 0.5)) * float2(1.05, 1.15);
    float vig = 1.0 - smoothstep(0.35, 1.0, clamp(length(vv), 0.0, 1.0));
    float k = clamp(a * 2.0, 0.0, 1.0);
    col *= mix(1.0, 0.93 + 0.07 * vig, k);

    float n = hash21(fragCoord) - 0.5;
    col += float3(n, n, n) * (0.010 + 0.014 * a);

    return half4(clamp(col, float3(0.0, 0.0, 0.0), float3(1.0, 1.0, 1.0)), 1.0);
}
"""
    }
}
