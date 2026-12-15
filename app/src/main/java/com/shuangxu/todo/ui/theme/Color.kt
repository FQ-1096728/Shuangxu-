package com.shuangxu.todo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Nexio 课程表（NexioUI / MiUiX 体系）风格配色。
 *
 * 取色来源：NexioUI `NexioLightColorScheme` / `NexioDarkColorScheme` 与 HyperOS 4 截图：
 * - 浅色：页面底 #F4F4F4，卡片纯白 #FFFFFF，强调蓝 #3482FF，三级容器 #EAF2FF；
 * - 深色：页面底 #000000，卡片 #242424，最高容器 #2D2D2D，强调蓝 #277AF7；
 * - 文字：主文字纯黑 / #F2F2F2，次文字 #959595（深色 #8C8C8C），分割线 6% 黑 / 10% 白；
 * - 优先级三色与成功 / 警告色保留业务语义，仅错误红对齐 Nexio 的 #E94634 / #F12522。
 *
 * 字段名沿用旧版，界面调用点无需改动即可整体换肤。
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
    /** 卡片顶部柔和亮边（Nexio 扁平卡片不使用） */
    val glassHighlight: Color,
    /** 卡片内部反光（Nexio 扁平卡片不使用） */
    val glassSheen: Color,
    /** 底部弹层底色 */
    val sheetBackground: Color,
    /** 事项分级颜色：高 / 中 / 低 */
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    /** 页面 / 卡片 / 次表面（旧 mi* 令牌，与 Nexio 语义一一对应） */
    val miBackground: Color,
    val miCard: Color,
    val miCardAlt: Color,
    val miSearch: Color,
    val miDivider: Color,
    val miTextPrimary: Color,
    val miTextSecondary: Color,
    val isDark: Boolean,

    /* ---- 组件表面令牌（Nexio 扁平实色表面） ---- */
    /** 事项卡片、设置分组：纯白 / #242424 */
    val glassCard: Color,
    /** 日历面板、空状态：纯白 / #242424 */
    val glassPanel: Color,
    /** 顶部通栏（无边框透明，仅占位） */
    val glassTopBar: Color,
    /** 导航胶囊：浅 50% #FAFAFA / 深 60% #242424 */
    val glassNav: Color,
    /** 设置整页底色：#F4F4F4 / #000000 */
    val glassChrome: Color,
    /** 底部弹层：纯白 / #242424 */
    val glassSheet: Color,
    /** 高对比度描边：Nexio 普通卡片不描边 */
    val glassBorder: Color,
    /** 顶部镜面光（不使用） */
    val glassSpecular: Color,
    /** 顶栏圆形按钮填充：#F0F0F0 / #2D2D2D */
    val controlOn: Color,
    /** 底部导航滑块：Nexio CapsuleSlider 的 6% 黑 / 10% 白 */
    val navSliderStart: Color,
    val navSliderEnd: Color,
    val navSliderBorder: Color,
    /** 控件轨道 / 细分割线 */
    val glassTrack: Color,
    val glassHairline: Color,
    /** 浮层投影：极轻的中性黑 */
    val glassShadow: Color
)

val LightShuangxuColors = ShuangxuColors(
    background = Color(0xFFF4F4F4),
    surfaceGlass = Color(0xFFFFFFFF),
    surfaceStrong = Color(0xFFFFFFFF),
    border = Color(0xFFD9D9D9),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF959595),
    textTertiary = Color(0xFFB2B2B2),
    accent = Color(0xFF3482FF),
    accentSoft = Color(0xFFEAF2FF),
    glowStart = Color(0xFF3482FF),
    glowEnd = Color(0xFFEAF2FF),
    success = Color(0xFF34C759),
    warning = Color(0xFFFF9500),
    danger = Color(0xFFE94634),
    divider = Color(0x0F000000),
    glassHighlight = Color(0x00FFFFFF),
    glassSheen = Color(0x00FFFFFF),
    sheetBackground = Color(0xFFFFFFFF),
    priorityHigh = Color(0xFFF06D78),
    priorityMedium = Color(0xFFE8B052),
    priorityLow = Color(0xFF4FC7A6),
    miBackground = Color(0xFFF4F4F4),
    miCard = Color(0xFFFFFFFF),
    miCardAlt = Color(0xFFF0F0F0),
    miSearch = Color(0xFFECECEC),
    miDivider = Color(0x0F000000),
    miTextPrimary = Color(0xFF000000),
    miTextSecondary = Color(0xFF959595),
    isDark = false,
    glassCard = Color(0xFFFFFFFF),
    glassPanel = Color(0xFFFFFFFF),
    glassTopBar = Color(0xFFFFFFFF),
    glassNav = Color(0x80FAFAFA),
    glassChrome = Color(0xFFF4F4F4),
    glassSheet = Color(0xFFFFFFFF),
    glassBorder = Color(0x0A000000),
    glassSpecular = Color(0x00FFFFFF),
    controlOn = Color(0xFFF0F0F0),
    navSliderStart = Color(0x0F000000),
    navSliderEnd = Color(0x0F000000),
    navSliderBorder = Color(0x00000000),
    glassTrack = Color(0x0F000000),
    glassHairline = Color(0x0F000000),
    glassShadow = Color(0x14000000)
)

val DarkShuangxuColors = ShuangxuColors(
    background = Color(0xFF000000),
    surfaceGlass = Color(0xFF242424),
    surfaceStrong = Color(0xFF242424),
    border = Color(0xFF404040),
    textPrimary = Color(0xFFF2F2F2),
    textSecondary = Color(0xFF8C8C8C),
    textTertiary = Color(0xFF666666),
    accent = Color(0xFF277AF7),
    accentSoft = Color(0xFF2B3B54),
    glowStart = Color(0xFF277AF7),
    glowEnd = Color(0xFF2B3B54),
    success = Color(0xFF30D158),
    warning = Color(0xFFFF9F0A),
    danger = Color(0xFFF12522),
    divider = Color(0x1AFFFFFF),
    glassHighlight = Color(0x00FFFFFF),
    glassSheen = Color(0x00FFFFFF),
    sheetBackground = Color(0xFF242424),
    priorityHigh = Color(0xFFF27783),
    priorityMedium = Color(0xFFF0BE68),
    priorityLow = Color(0xFF5FD3AC),
    miBackground = Color(0xFF000000),
    miCard = Color(0xFF242424),
    miCardAlt = Color(0xFF2D2D2D),
    miSearch = Color(0xFF2D2D2D),
    miDivider = Color(0x1AFFFFFF),
    miTextPrimary = Color(0xFFF2F2F2),
    miTextSecondary = Color(0xFF8C8C8C),
    isDark = true,
    glassCard = Color(0xFF242424),
    glassPanel = Color(0xFF242424),
    glassTopBar = Color(0xFF242424),
    glassNav = Color(0x99242424),
    glassChrome = Color(0xFF000000),
    glassSheet = Color(0xFF242424),
    glassBorder = Color(0x14FFFFFF),
    glassSpecular = Color(0x00FFFFFF),
    controlOn = Color(0xFF2D2D2D),
    navSliderStart = Color(0x1AFFFFFF),
    navSliderEnd = Color(0x1AFFFFFF),
    navSliderBorder = Color(0x00000000),
    glassTrack = Color(0x1AFFFFFF),
    glassHairline = Color(0x1AFFFFFF),
    glassShadow = Color(0x66000000)
)
