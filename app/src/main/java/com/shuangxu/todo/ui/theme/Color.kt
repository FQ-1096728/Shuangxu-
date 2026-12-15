package com.shuangxu.todo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 柔光玻璃配色：纯色底 + 半透明磨砂面 + 镜面描边。
 * themeMode 可在设置页切换，深浅两套独立定义。
 *
 * 布局、字号、圆角、原配色（文字 / 强调 / 优先级三色）全部沿用旧版，
 * 这里新增的只是「材质令牌」：四档玻璃填充、描边、顶部高光、投影与底部导航滑块。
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
    /** 小米官方风格：深色纯黑底 / 深灰卡片（保留给不参与玻璃的纯色块） */
    val miBackground: Color,
    val miCard: Color,
    val miCardAlt: Color,
    val miSearch: Color,
    val miDivider: Color,
    val miTextPrimary: Color,
    val miTextSecondary: Color,
    val isDark: Boolean,

    /* ---- 柔光玻璃材质令牌（design/soft-glass-ui/tokens.css） ---- */
    /** Thin / Regular：事项卡片、设置分组，浅 56% 白 / 深 54% 深灰 */
    val glassCard: Color,
    /** Panel：日历面板、空状态，浅 50% 白 / 深 50% 深灰 */
    val glassPanel: Color,
    /** Thick：顶部通栏，浅 52% 白 / 深 64% 墨 */
    val glassTopBar: Color,
    /** Chrome：导航胶囊、添加圆钮、设置页，浅 58% 白 / 深 60% 墨 */
    val glassNav: Color,
    /** Chrome：弹层、设置整页更厚一档，浅 74% / 深 72% */
    val glassChrome: Color,
    /** Sheet：底部弹层（Dialog 窗口内取高不透明，避免透出后方压暗的内容发灰） */
    val glassSheet: Color,
    /** 1dp 镜面描边：浅 72% 白 / 深 13% 白 */
    val glassBorder: Color,
    /** 顶部柔和镜面光：浅 50% 白 / 深 11% 白 */
    val glassSpecular: Color,
    /** 顶部栏圆形按钮填充：浅 88% 白 / 深 14% 白 */
    val controlOn: Color,
    /** 底部导航滑块：中性半透明强调块，与胶囊同心 */
    val navSliderStart: Color,
    val navSliderEnd: Color,
    val navSliderBorder: Color,
    /** 控件轨道 / 细分割线 */
    val glassTrack: Color,
    val glassHairline: Color,
    /** 玻璃投影：浅色为蓝灰、深色压黑 */
    val glassShadow: Color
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
    glassHighlight = Color(0xF5FFFFFF),
    glassSheen = Color(0x24FFFFFF),
    sheetBackground = Color(0xF7FAFBFE),
    priorityHigh = Color(0xFFF06D78),
    priorityMedium = Color(0xFFE8B052),
    priorityLow = Color(0xFF4FC7A6),
    miBackground = Color(0xFFF2F4FA),
    miCard = Color(0xFFFFFFFF),
    miCardAlt = Color(0xFFF1F1F3),
    miSearch = Color(0xFFE9E9ED),
    miDivider = Color(0x14000000),
    miTextPrimary = Color(0xFF1A1A1A),
    miTextSecondary = Color(0xFF8A8A8F),
    isDark = false,
    glassCard = Color(0x8FFFFFFF),
    glassPanel = Color(0x80FFFFFF),
    glassTopBar = Color(0x85FFFFFF),
    glassNav = Color(0x94FFFFFF),
    glassChrome = Color(0xBDF6F8FD),
    glassSheet = Color(0xF7FAFBFE),
    glassBorder = Color(0xB8FFFFFF),
    glassSpecular = Color(0x80FFFFFF),
    controlOn = Color(0xE0FFFFFF),
    navSliderStart = Color(0x1A1B2138),
    navSliderEnd = Color(0x0F1B2138),
    navSliderBorder = Color(0x0F1B2138),
    glassTrack = Color(0x0F1B2138),
    glassHairline = Color(0x141B2138),
    glassShadow = Color(0x33253A78)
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
    glassHighlight = Color(0x33FFFFFF),
    glassSheen = Color(0x0FC7DBFF),
    sheetBackground = Color(0xF212141C),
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
    isDark = true,
    glassCard = Color(0x8A202430),
    glassPanel = Color(0x801A1D28),
    glassTopBar = Color(0xA310121A),
    glassNav = Color(0x991A1C26),
    glassChrome = Color(0xB808090E),
    glassSheet = Color(0xF212141C),
    glassBorder = Color(0x21FFFFFF),
    glassSpecular = Color(0x1CFFFFFF),
    controlOn = Color(0x24FFFFFF),
    navSliderStart = Color(0x29FFFFFF),
    navSliderEnd = Color(0x17FFFFFF),
    navSliderBorder = Color(0x1AFFFFFF),
    glassTrack = Color(0x17FFFFFF),
    glassHairline = Color(0x17FFFFFF),
    glassShadow = Color(0xA6000000)
)
