package com.shuangxu.todo.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme

/** 组件圆角，由设置页滑块控制，全局生效 */
val LocalCornerRadius = compositionLocalOf { 22.dp }

/**
 * 卡片阴影强度（0.6–1.6，默认 1）。
 * 只影响卡片与导航的投影深度、描边浓度，不改任何布局尺寸。
 */
val LocalGlassScale = compositionLocalOf { 1f }

/** 当前液态玻璃配色 */
val LocalShuangxuColors = compositionLocalOf { LightShuangxuColors }

/** themeMode: 0=跟随系统 1=浅色 2=深色 */
@Composable
fun resolveDarkMode(themeMode: Int): Boolean = when (themeMode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

// NexioUI 字号阶梯（NexioTextStyles）：
// title1 32/40 · title2 24/30 · title3 20/26 · main 17/24 · body1 17/24 · body2 14/19
// button 17 · footnote1 13/18 · footnote2 11/14 · subtitle 14 Medium · 极小标签 12/16 Medium
private val ShuangxuTypography = Typography(
    displayLarge = TextStyle(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Medium),
    displayMedium = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Medium),
    displaySmall = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Medium),
    headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium),
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
)

// NexioUI 形状阶梯：小控件 8–12dp，卡片 16–20dp，悬浮层 24–28dp
private val ShuangxuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ShuangxuTheme(
    themeMode: Int = 0,
    glassScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val dark = resolveDarkMode(themeMode)
    val colors = if (dark) DarkShuangxuColors else LightShuangxuColors

    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            secondary = colors.glowStart,
            surface = colors.surfaceGlass,
            onSurface = colors.textPrimary,
            background = colors.background,
            onBackground = colors.textPrimary,
            outline = colors.divider
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            secondary = colors.glowStart,
            surface = colors.surfaceGlass,
            onSurface = colors.textPrimary,
            background = colors.background,
            onBackground = colors.textPrimary,
            outline = colors.divider
        )
    }

    val (reduceMotion, reduceTransparency, highContrast) = rememberAccessibilityPrefs()
    // 全局按压指示替换为 Nexio 的整块淡色覆盖（非水波纹），一处定义所有可点击控件受益
    val nexioIndication = rememberNexioIndication()
    CompositionLocalProvider(
        LocalShuangxuColors provides colors,
        LocalGlassScale provides glassScale.coerceIn(0.6f, 1.6f),
        LocalReduceMotion provides reduceMotion,
        LocalReduceTransparency provides reduceTransparency,
        LocalHighContrast provides highContrast,
        LocalIndication provides nexioIndication
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ShuangxuTypography,
            shapes = ShuangxuShapes,
            content = content
        )
    }
}
