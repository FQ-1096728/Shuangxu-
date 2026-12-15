package com.shuangxu.todo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 小米官方（HyperOS）风格配色：纯色底面 + 实色大圆角卡片 + 极淡描边 + 轻投影。
 * themeMode 可在设置页切换，深浅两套独立定义。
 *
 * 布局、字号、圆角、原配色（文字 / 强调 / 优先级三色）全部沿用旧版，
 * 这里只调整「组件表面」令牌：卡片 / 面板 / 导航胶囊的实色填充、描边、投影与滑块。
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
    /** 卡片顶部柔和亮边（小米风格下不使用） */
    val glassHighlight: Color,
    /** 卡片内部反光（小米风格下不使用） */
    val glassSheen: Color,
    /** 底部弹层底色 */
    val sheetBackground: Color,
    /** 事项分级颜色：高 / 中 / 低 */
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    /** 小米官方风格：浅色浅灰底 / 深色纯黑底；纯色卡片面 */
    val miBackground: Color,
    val miCard: Color,
    val miCardAlt: Color,
    val miSearch: Color,
    val miDivider: Color,
    val miTextPrimary: Color,
    val miTextSecondary: Color,
    val isDark: Boolean,

    /* ---- 组件表面令牌（小米 HyperOS 风格，实色卡片） ---- */
    /** 事项卡片、设置分组、筛选胶囊：纯白 / 深灰 */
    val glassCard: Color,
    /** 日历面板、空状态：纯白 / 深灰 */
    val glassPanel: Color,
    /** 顶部通栏（已改为无边框透明，保留令牌占位） */
    val glassTopBar: Color,
    /** 导航胶囊、添加圆钮：纯白 / 深灰 */
    val glassNav: Color,
    /** 设置整页：纯白 / 近黑 */
    val glassChrome: Color,
    /** 底部弹层：纯白 / 深灰 */
    val glassSheet: Color,
    /** 1dp 极淡描边：浅 7% 墨蓝 / 深 8% 白 */
    val glassBorder: Color,
    /** 顶部镜面光（小米风格下不使用） */
    val glassSpecular: Color,
    /** 顶栏圆形按钮填充：纯白 / 深灰 */
    val controlOn: Color,
    /** 底部导航滑块：与胶囊同心的实色选中胶囊（浅淡蓝 / 深蓝灰） */
    val navSliderStart: Color,
    val navSliderEnd: Color,
    val navSliderBorder: Color,
    /** 控件轨道 / 细分割线 */
    val glassTrack: Color,
    val glassHairline: Color,
    /** 卡片投影：浅色淡蓝灰、深色压黑 */
    val glassShadow: Color
)

val LightShuangxuColors = ShuangxuColors(
    background = Color(0xFFF2F4FA),
    surfaceGlass = Color(0xFFFFFFFF),
    surfaceStrong = Color(0xFFFFFFFF),
    border = Color(0xFFE6E8EF),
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
    glassHighlight = Color(0x00FFFFFF),
    glassSheen = Color(0x00FFFFFF),
    sheetBackground = Color(0xFFFFFFFF),
    priorityHigh = Color(0xFFF06D78),
    priorityMedium = Color(0xFFE8B052),
    priorityLow = Color(0xFF4FC7A6),
    miBackground = Color(0xFFF2F4FA),
    miCard = Color(0xFFFFFFFF),
    miCardAlt = Color(0xFFF1F3F7),
    miSearch = Color(0xFFECEFF5),
    miDivider = Color(0x14000000),
    miTextPrimary = Color(0xFF1A1A1A),
    miTextSecondary = Color(0xFF8A8A8F),
    isDark = false,
    glassCard = Color(0xFFFFFFFF),
    glassPanel = Color(0xFFFFFFFF),
    glassTopBar = Color(0xFFFFFFFF),
    glassNav = Color(0xFFFFFFFF),
    glassChrome = Color(0xFFFFFFFF),
    glassSheet = Color(0xFFFFFFFF),
    glassBorder = Color(0x121B2138),
    glassSpecular = Color(0x00FFFFFF),
    controlOn = Color(0xFFFFFFFF),
    navSliderStart = Color(0xFFE8F0FF),
    navSliderEnd = Color(0xFFE8F0FF),
    navSliderBorder = Color(0x00000000),
    glassTrack = Color(0x0F1B2138),
    glassHairline = Color(0x141B2138),
    glassShadow = Color(0x1F1B2138)
)

val DarkShuangxuColors = ShuangxuColors(
    background = Color(0xFF000000),
    surfaceGlass = Color(0xFF1C1C1E),
    surfaceStrong = Color(0xFF242426),
    border = Color(0xFF2C2C30),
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
    glassHighlight = Color(0x00FFFFFF),
    glassSheen = Color(0x00FFFFFF),
    sheetBackground = Color(0xFF1C1C1E),
    priorityHigh = Color(0xFFF27783),
    priorityMedium = Color(0xFFF0BE68),
    priorityLow = Color(0xFF5FD3AC),
    miBackground = Color(0xFF000000),
    miCard = Color(0xFF1C1C1E),
    miCardAlt = Color(0xFF26262A),
    miSearch = Color(0xFF1A1A1C),
    miDivider = Color(0x14FFFFFF),
    miTextPrimary = Color(0xFFFFFFFF),
    miTextSecondary = Color(0xFF9A9AA0),
    isDark = true,
    glassCard = Color(0xFF1C1C1E),
    glassPanel = Color(0xFF1C1C1E),
    glassTopBar = Color(0xFF1C1C1E),
    glassNav = Color(0xFF1F1F21),
    glassChrome = Color(0xFF121214),
    glassSheet = Color(0xFF1C1C1E),
    glassBorder = Color(0x14FFFFFF),
    glassSpecular = Color(0x00FFFFFF),
    controlOn = Color(0xFF2A2A2D),
    navSliderStart = Color(0xFF2F3A55),
    navSliderEnd = Color(0xFF2F3A55),
    navSliderBorder = Color(0x00000000),
    glassTrack = Color(0x17FFFFFF),
    glassHairline = Color(0x1AFFFFFF),
    glassShadow = Color(0x99000000)
)
