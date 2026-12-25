package com.shuangxu.todo.ui.glass

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.softglass.GlassPreset
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BarFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.GlassFill
import com.haooz.softglass.glass.GlassTone
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.glass.ThemeFill
import com.haooz.softglass.glass.applySoftGlassLive
import androidx.compose.ui.Modifier

/**
 * 柔光玻璃接入层：全部走参考项目 NexioSchedule 使用的同一套引擎 SoftGlass
 * （[com.github.HaoZai000.SoftGlass:softglass:0.1.12]）。
 *
 * Android 16 上的实现路径不是系统私有接口，而是纯 Compose + 平台公开渲染能力：
 * 1. 采样层：`Modifier.layerBackdrop` 把玻璃下方的内容录进一个 [androidx.compose.ui.graphics.layer.GraphicsLayer]；
 * 2. 玻璃节点：`Modifier.drawBackdrop` 在自己的离屏 GraphicsLayer 上，按屏幕坐标把采样层画进来，
 *    挂一条 RenderEffect 链（BlurEffect 高斯模糊 → AGSL RuntimeShader 做倒角折射 / 方向光 / 压暗），
 *    再按连续圆角形状裁剪、由库自己画投影；
 * 3. 动画：按压 / 拖动只改图层变换（缩放、位移）和 uniform，不重建采样层。
 *
 * 本文件只做「按本 App 的配色与档位取样式 + 组装效果链」的轻包装，渲染全部由库完成。
 */

/** 玻璃采样源：被玻璃覆盖的内容（列表、笔记等）挂到它上面。 */
@Composable
fun rememberGlassBackdrop(): LayerBackdrop = rememberLayerBackdrop()

/**
 * 把节点内容录进 [backdrop] 作为玻璃采样源，并原样显示。
 *
 * 列表滚动 / 翻页时内容节点会重绘，`alwaysRecord` 保证每次重绘都刷新采样层；
 * 静止时节点不重绘，也就不会重复录制。玻璃节点必须是本节点的兄弟或祖先，不能包在里面。
 */
fun Modifier.glassBackdropSource(backdrop: GlassBackdrop): Modifier =
    this.layerBackdrop(backdrop as LayerBackdrop, alwaysRecord = true)

/**
 * 悬浮控件（chrome）材质样式：与参考项目 `AppMaterialSettings.chromeGlassStyle` 同一条解析。
 * 深色/浅色各一份，按基调（BrightLargeTone / BrightTone）和填充（BarFill / ThemeFill）缓存。
 */
@Composable
fun rememberChromeGlassStyle(
    isDark: Boolean,
    tone: GlassTone = BrightLargeTone,
    fill: GlassFill = BarFill,
): SoftGlassStyle = remember(isDark, tone, fill) {
    GlassPreset.Default.style.copy(fill = fill, tone = tone).filled(isDark)
}

/** 顶栏按钮 / 搜索胶囊等常规悬浮控件用的样式（BrightTone + ThemeFill）。 */
@Composable
fun rememberControlGlassStyle(isDark: Boolean): SoftGlassStyle =
    rememberChromeGlassStyle(isDark, tone = BrightTone, fill = ThemeFill)

/**
 * 实时玻璃效果链（参考 LiquidGlassBottomBar / IconButton 的同一条）：
 * 先把采样层按 [blurRadius] 高斯模糊，再交给 AGSL `SOFT_GLASS_LIVE_SHADER` 做倒角折射、
 * 边缘高光、压暗与调色。
 *
 * 必须 `remember` 成稳定引用：`drawBackdrop` 按引用比较 effects，lambda 每次新建会让节点
 * 每帧重建 RenderEffect。`key` 是 AGSL 程序缓存键，同 key 共用一份 uniform，
 * 不同尺寸 / 样式的控件必须给不同 key。
 *
 * @param radiusPx 胶囊传 null（圆角 = 短边一半）；圆角矩形传实际圆角 px
 */
@Composable
fun rememberLiveGlassEffects(
    style: SoftGlassStyle,
    key: String,
    blurRadius: Dp = 6.dp,
    radiusPx: Float? = null,
): GlassEffectScope.() -> Unit {
    val blurPx = with(LocalDensity.current) { blurRadius.toPx() }
    return remember(style, key, blurPx, radiusPx) {
        {
            blur(blurPx)
            runtimeShaderEffect(
                key = key,
                shaderString = SOFT_GLASS_LIVE_SHADER,
                uniformShaderName = "content",
            ) {
                applySoftGlassLive(
                    style = style,
                    panelWidth = size.width,
                    panelHeight = size.height,
                    padding = padding,
                    radiusPx = radiusPx,
                )
            }
        }
    }
}

/** 顶栏渐进模糊的最大半径：与参考项目 ProgressiveBlurTopBar 的 10.8dp 一致。 */
private val ProgressiveBlurMaxRadius = 10.8.dp

/** 顶栏色调浓度：参考默认 0.2。 */
const val ProgressiveBlurTintIntensity: Float = 0.2f

/**
 * 顶栏「渐进模糊」效果链（参考 ProgressiveBlurTopBar / COUI 原生顶栏）：
 * 一条矩形带，AGSL 沿 Y 轴以黄金角螺旋取 24 个样本做变半径高斯 —— 顶部 10.8dp、
 * 越往下越清，底部淡出透明；再叠一遍 9 点降噪 pass。不依赖 RenderEffect 模糊。
 *
 * 采样全部镜像折回内容区，所以 `padding = 0`，阴影关闭。
 */
@Composable
fun rememberProgressiveBlurEffects(
    key: String,
    tintColor: Color,
    tintIntensity: Float = ProgressiveBlurTintIntensity,
    edgeFadeStart: Float = 0.88f,
): GlassEffectScope.() -> Unit {
    val maxRadiusPx = with(LocalDensity.current) { ProgressiveBlurMaxRadius.toPx() }
    val denoiseKey = remember(key) { "${key}_denoise" }
    return remember(key, denoiseKey, tintColor, tintIntensity, edgeFadeStart, maxRadiusPx) {
        {
            padding = 0f
            val contentW = size.width * downsampleScale
            val contentH = size.height * downsampleScale
            run {
                runtimeShaderEffect(
                    key = key,
                    shaderString = PROGRESSIVE_BLUR_SHADER,
                    uniformShaderName = "content",
                ) {
                    setFloatUniform("contentOrigin", 0f, 0f)
                    setFloatUniform("contentSize", contentW, contentH)
                    setFloatUniform("maxRadius", maxRadiusPx * downsampleScale)
                    setFloatUniform("edgeFadeStart", edgeFadeStart)
                    setColorUniform("tint", tintColor)
                    setFloatUniform("tintIntensity", tintIntensity)
                }
            }
            run {
                runtimeShaderEffect(
                    key = denoiseKey,
                    shaderString = PROGRESSIVE_DENOISE_SHADER,
                    uniformShaderName = "content",
                ) {
                    setFloatUniform("contentOrigin", 0f, 0f)
                    setFloatUniform("contentSize", contentW, contentH)
                    setFloatUniform("maxRadius", maxRadiusPx * downsampleScale)
                }
            }
        }
    }
}

/** 当前系统是否具备实时玻璃渲染的最低条件（RenderEffect：Android 12+）。 */
fun isLiveGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// ---------------------------------------------------------------------------
// 顶栏渐进模糊 AGSL（取自参考项目 NexioUI ProgressiveBlurShaders.kt，Apache-2.0）
// ---------------------------------------------------------------------------

private const val MIRROR_GAIN = 2.5f
private const val BLUR_TAPS = 24
private const val DENOISE_TAPS = 9
private const val DENOISE_RADIUS_RATIO = 0.3f
private const val GAUSS_FALLOFF = 0.85f

private const val SOFTER_STEP = """
float softerstep(float a, float b, float x) {
    float s = clamp((x - a) / max(b - a, 0.0001), 0.0, 1.0);
    return s * s * s * (s * (s * 6.0 - 15.0) + 10.0);
}
"""

private const val PROGRESSIVE_BLUR_SHADER = """
uniform shader content;
uniform float2 contentOrigin;
uniform float2 contentSize;
uniform float maxRadius;
uniform float edgeFadeStart;
layout(color) uniform half4 tint;
uniform float tintIntensity;

const float MIRROR_GAIN = $MIRROR_GAIN;

$SOFTER_STEP

float hash12(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

half4 progressiveBlur(float2 coord, float radius) {
    if (radius < 0.5) {
        return content.eval(coord);
    }
    float h = hash12(coord);
    float2 dir = float2(cos(h * 6.2831853), sin(h * 6.2831853));
    float2 g = float2(cos(2.39996323), sin(2.39996323));
    half4 sum = half4(0.0);
    float wsum = 0.0;
    float2 span = max(contentSize - 1.0, float2(1.0));
    for (int i = 0; i < $BLUR_TAPS; i++) {
        float fi = float(i);
        float ff = (fi + 0.5) / $BLUR_TAPS.0;
        float r = radius * sqrt(ff);
        r *= 0.90 + 0.20 * fract(h * 93.9898 + fi * 0.7548776662);
        float2 o = dir * r;
        float w = exp(-ff / $GAUSS_FALLOFF);
        float2 relRaw = coord + o - contentOrigin;
        float2 rel = abs(relRaw);
        rel += max(-relRaw, float2(0.0)) * (MIRROR_GAIN - 1.0);
        rel = clamp(rel, float2(0.0), span);
        half4 c = content.eval(contentOrigin + rel);
        if (c.a > 0.02) {
            sum += c * w;
            wsum += w;
        }
        dir = float2(dir.x * g.x - dir.y * g.y, dir.x * g.y + dir.y * g.x);
    }
    if (wsum < 0.0001) {
        return content.eval(coord);
    }
    return sum / wsum;
}

half4 main(float2 coord) {
    float2 local = coord - contentOrigin;
    if (local.x < 0.0 || local.y < 0.0 ||
        local.x >= contentSize.x || local.y >= contentSize.y) {
        return content.eval(coord);
    }
    float t = clamp(local.y / max(contentSize.y, 1.0), 0.0, 1.0);
    float u = 1.0 - smoothstep(0.0, 1.0, t);
    half4 color = progressiveBlur(coord, maxRadius * u);
    float edge = softerstep(edgeFadeStart, 1.0, t);
    color *= (1.0 - edge);
    if (tintIntensity > 0.0) {
        color = mix(color, tint * (1.0 - edge), tintIntensity * u);
    }
    return color;
}
"""

private const val PROGRESSIVE_DENOISE_SHADER = """
uniform shader content;
uniform float2 contentOrigin;
uniform float2 contentSize;
uniform float maxRadius;

const float MIRROR_GAIN = $MIRROR_GAIN;

half4 main(float2 coord) {
    float2 local = coord - contentOrigin;
    if (local.x < 0.0 || local.y < 0.0 ||
        local.x >= contentSize.x || local.y >= contentSize.y) {
        return content.eval(coord);
    }
    float t = clamp(local.y / max(contentSize.y, 1.0), 0.0, 1.0);
    float r = maxRadius * (1.0 - smoothstep(0.0, 1.0, t)) * $DENOISE_RADIUS_RATIO;
    if (r < 2.5) {
        return content.eval(coord);
    }
    half4 sum = content.eval(coord) * half4(2.0);
    float wsum = 2.0;
    float2 dir = float2(1.0, 0.0);
    float2 g = float2(cos(2.39996323), sin(2.39996323));
    float2 span = max(contentSize - 1.0, float2(1.0));
    for (int i = 0; i < $DENOISE_TAPS; i++) {
        float2 relRaw = coord + dir * r - contentOrigin;
        float2 rel = abs(relRaw);
        rel += max(-relRaw, float2(0.0)) * (MIRROR_GAIN - 1.0);
        rel = clamp(rel, float2(0.0), span);
        half4 c = content.eval(contentOrigin + rel);
        if (c.a > 0.02) {
            sum += c;
            wsum += 1.0;
        }
        dir = float2(dir.x * g.x - dir.y * g.y, dir.x * g.y + dir.y * g.x);
    }
    return sum / wsum;
}
"""
