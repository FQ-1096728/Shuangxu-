package com.shuangxu.todo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 液态玻璃配色：低饱和底色 + 半透明玻璃层 + 镜面高光边缘。
 * themeMode 可在设置页切换，深浅两套独立定义。
 */
data class ShuangxuColors(
    val background: Color,
    val surfaceGlass: Color,
    val surfaceStrong: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val glowStart: Color,
    val glowEnd: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val divider: Color,
    /** 玻璃顶部镜面高光 */
    val glassHighlight: Color,
    /** 玻璃内部斜向反光 */
    val glassSheen: Color,
    /** 底部弹层底色 */
    val sheetBackground: Color,
    /** 事项分级颜色：高 / 中 / 低 */
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    /** 小米官方风格：深色纯黑底 / 深灰分组卡片 */
    val miBackground: Color,
    val miCard: Color,
    val miCardAlt: Color,
    val miSearch: Color,
    val miDivider: Color,
    val miTextPrimary: Color,
    val miTextSecondary: Color,
    val isDark: Boolean
)

val LightShuangxuColors = ShuangxuColors(
    background = Color(0xFFF2F4FA),
    surfaceGlass = Color(0xA6FFFFFF),
    surfaceStrong = Color(0xD9FFFFFF),
    border = Color(0x59FFFFFF),
    textPrimary = Color(0xFF1B2138),
    textSecondary = Color(0xFF626B85),
    textTertiary = Color(0xFF9099AD),
    accent = Color(0xFF4B7FE8),
    accentSoft = Color(0x1F4B7FE8),
    glowStart = Color(0xFFA9C4FF),
    glowEnd = Color(0xFFB8EEE4),
    success = Color(0xFF35A985),
    warning = Color(0xFFDFA03A),
    danger = Color(0xFFE46170),
    divider = Color(0x1F4B7FE8),
    glassHighlight = Color(0x8FFFFFFF),
    glassSheen = Color(0x24FFFFFF),
    sheetBackground = Color(0xFFF5F5F7),
    priorityHigh = Color(0xFFF06D78),
    priorityMedium = Color(0xFFE8B052),
    priorityLow = Color(0xFF4FC7A6),
    miBackground = Color(0xFFF5F5F7),
    miCard = Color(0xFFFFFFFF),
    miCardAlt = Color(0xFFF1F1F3),
    miSearch = Color(0xFFE9E9ED),
    miDivider = Color(0x14000000),
    miTextPrimary = Color(0xFF1A1A1A),
    miTextSecondary = Color(0xFF8A8A8F),
    isDark = false
)

val DarkShuangxuColors = ShuangxuColors(
    background = Color(0xFF000000),
    surfaceGlass = Color(0x1F33456B),
    surfaceStrong = Color(0x66222C44),
    border = Color(0x33BFD5FF),
    textPrimary = Color(0xFFF2F5FF),
    textSecondary = Color(0xFFA3AEC8),
    textTertiary = Color(0xFF6F7B98),
    accent = Color(0xFF78ACFF),
    accentSoft = Color(0x3378ACFF),
    glowStart = Color(0xFF31528F),
    glowEnd = Color(0xFF2E5C7E),
    success = Color(0xFF5FD3AC),
    warning = Color(0xFFF0BC6B),
    danger = Color(0xFFF0838E),
    divider = Color(0x2678ACFF),
    glassHighlight = Color(0x4FE8F2FF),
    glassSheen = Color(0x0FC7DBFF),
    sheetBackground = Color(0xFF000000),
    priorityHigh = Color(0xFFF27783),
    priorityMedium = Color(0xFFF0BE68),
    priorityLow = Color(0xFF5FD3AC),
    miBackground = Color(0xFF000000),
    miCard = Color(0xFF1C1C1E),
    miCardAlt = Color(0xFF262628),
    miSearch = Color(0xFF1A1A1C),
    miDivider = Color(0x14FFFFFF),
    miTextPrimary = Color(0xFFFFFFFF),
    miTextSecondary = Color(0xFF9A9AA0),
    isDark = true
)
