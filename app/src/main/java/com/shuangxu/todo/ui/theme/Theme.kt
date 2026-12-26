package com.shuangxu.todo.ui.theme

import androidx.compose.foundation.LocalIndication
import com.shuangxu.todo.ui.nexioui.NexioThemeShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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

// NexioUI 字号阶梯（NexioTextStyles）：所有字号统一来自 NexioTheme.textStyles，
// MaterialTheme.typography 只是同一套令牌的别名映射，页面里不再散写数字 sp。
private val ShuangxuTypography: Typography = NexioTextStyles().let { t ->
    Typography(
        displayLarge = t.displayLarge,
        displayMedium = t.displayMedium,
        displaySmall = t.title1,
        headlineLarge = t.headlineLarge,
        headlineMedium = t.title2,
        headlineSmall = t.sectionTitle,
        titleLarge = t.title3,
        titleMedium = t.main,
        titleSmall = t.label,
        bodyLarge = t.main,
        bodyMedium = t.body2,
        bodySmall = t.footnote1,
        labelLarge = t.subtitle,
        labelMedium = t.caption,
        labelSmall = t.footnote2
    )
}

// NexioUI 形状阶梯：小控件 8–12dp，卡片 16–20dp，悬浮层 24–28dp；全部走 G2 连续曲率圆角
private val ShuangxuShapes = Shapes(
    extraSmall = NexioThemeShape(8.dp),
    small = NexioThemeShape(12.dp),
    medium = NexioThemeShape(14.dp),
    large = NexioThemeShape(20.dp),
    extraLarge = NexioThemeShape(24.dp)
)

/**
 * NexioUI 根主题（使用文档 4.1）：
 * `NexioTheme(isDark, colorScheme, textStyles, content)` 统一提供语义色板、字号阶梯、
 * 减弱动态 / 降低透明度 / 高对比度开关与全局按压指示，MaterialTheme 仅作为同令牌的别名映射。
 */
@Composable
fun NexioTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    colorScheme: ShuangxuColors = if (isDark) DarkShuangxuColors else LightShuangxuColors,
    textStyles: NexioTextStyles = NexioTextStyles(),
    glassScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val scheme = if (isDark) {
        darkColorScheme(
            primary = colorScheme.accent,
            onPrimary = Color.White,
            secondary = colorScheme.glowStart,
            surface = colorScheme.surfaceGlass,
            onSurface = colorScheme.textPrimary,
            background = colorScheme.background,
            onBackground = colorScheme.textPrimary,
            outline = colorScheme.divider
        )
    } else {
        lightColorScheme(
            primary = colorScheme.accent,
            onPrimary = Color.White,
            secondary = colorScheme.glowStart,
            surface = colorScheme.surfaceGlass,
            onSurface = colorScheme.textPrimary,
            background = colorScheme.background,
            onBackground = colorScheme.textPrimary,
            outline = colorScheme.divider
        )
    }

    val (reduceMotion, reduceTransparency, highContrast) = rememberAccessibilityPrefs()
    // 全局按压指示替换为 Nexio 的整块淡色覆盖（非水波纹），一处定义所有可点击控件受益
    val nexioIndication = rememberNexioIndication()
    CompositionLocalProvider(
        LocalShuangxuColors provides colorScheme,
        LocalNexioTextStyles provides textStyles,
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

@Composable
fun ShuangxuTheme(
    themeMode: Int = 0,
    glassScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val dark = resolveDarkMode(themeMode)
    NexioTheme(
        isDark = dark,
        colorScheme = if (dark) DarkShuangxuColors else LightShuangxuColors,
        glassScale = glassScale,
        content = content
    )
}
