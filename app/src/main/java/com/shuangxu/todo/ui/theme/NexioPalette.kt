package com.shuangxu.todo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * NexioUI 语义色板之外的固定功能色（图标底色、状态色）。
 *
 * 对应 NexioSchedule / HyperOS 的常用强调色；只用于图标、标签、状态点等小面积着色，
 * 不参与页面背景与卡片底色（那两类由 [ShuangxuColors] 的明暗令牌统一控制）。
 */
object NexioPalette {
    val Violet = Color(0xFF7B61FF)
    val Blue = Color(0xFF0A84FF)
    val Sky = Color(0xFF32ADE6)
    val Indigo = Color(0xFF5856D6)
    val Green = Color(0xFF34C759)
    val Orange = Color(0xFFE67E22)
    val Amber = Color(0xFFFF9500)
    val Red = Color(0xFFE74C3C)
    val Crimson = Color(0xFFFF3B30)
    val Purple = Color(0xFF9B59D0)
    val Teal = Color(0xFF5AC8FA)
    val Steel = Color(0xFF4A90E2)
    val Gray = Color(0xFF8E8E93)
    val Ink = Color(0xFF1C1C1E)
    val Slate = Color(0xFF6C5CE7)
    val Muted = Color(0xFF8F9CAE)

    /* ---- 表面 / 玻璃材质实现常量（集中收纳，页面不得直接写十六进制色值） ---- */
    val GlassSurfaceDark = Color(0xFF242424)
    val GlassSurfaceLight = Color(0xFFF8F8FA)
    val ChromeTintDark = Color(0xFF121214)
    val ChromeTintLight = Color(0xFFF4F4F4)
    val GlassBaseDark = Color(0xFF1C1C1E)
    val GlassBaseLight = Color(0xFFFAFAFC)
    val GlassHighContrastDark = Color(0xFF141416)
    val SwitchTrackOffDark = Color(0xFF505050)
    val SwitchTrackOffLight = Color(0xFFE5E5E5)
    val PillTrackDark = Color(0xFF3A3A3C)
    val ShadowDeep = Color(0x99000000)
    val ShadowSoft = Color(0x24000000)
    val SwitchShadow = Color(0x33000000)
    val SheenStrongDark = Color(0x59FFFFFF)
    val SheenStrongLight = Color(0xCCFFFFFF)
    val HairlineStrongDark = Color(0x66FFFFFF)
    val HairlineMidDark = Color(0x26FFFFFF)
    val HairlineEdgeDark = Color(0x40FFFFFF)
    val HairlineStrongLight = Color(0xA6FFFFFF)
    val HairlineSoftLight = Color(0x1F000000)
    val HairlineEdgeLight = Color(0x80FFFFFF)
}
