package com.shuangxu.todo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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

/** 组件圆角，由设置页滑块控制，全局生效 */
val LocalCornerRadius = compositionLocalOf { 22.dp }

/**
 * 柔光玻璃厚度（0.6–1.6，默认 1）。
 * 只影响玻璃的填充浓度、描边亮度和投影深浅，不改任何布局尺寸。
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

private val ShuangxuTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5f).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun ShuangxuTheme(themeMode: Int = 0, glassScale: Float = 1f, content: @Composable () -> Unit) {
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
    CompositionLocalProvider(
        LocalShuangxuColors provides colors,
        LocalGlassScale provides glassScale.coerceIn(0.6f, 1.6f),
        LocalReduceMotion provides reduceMotion,
        LocalReduceTransparency provides reduceTransparency,
        LocalHighContrast provides highContrast
    ) {
        MaterialTheme(colorScheme = scheme, typography = ShuangxuTypography, content = content)
    }
}
