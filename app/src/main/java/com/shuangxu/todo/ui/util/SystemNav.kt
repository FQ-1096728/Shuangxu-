package com.shuangxu.todo.ui.util

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 是否显示「悬浮在列表上方」的底部导航胶囊。
 *
 * 窄屏待办页为 true：导航栏不再单独占一行，而是叠在滚动内容上（v1.3.3 起玻璃模糊它正下方的内容）；
 * 宽屏改用左侧导航栏、笔记页没有底部导航，均为 false。
 */
val LocalFloatingNavBar = compositionLocalOf { true }

/** 悬浮导航胶囊总高：12dp 上间距 + 56dp 胶囊 */
val FloatingNavBarHeight: Dp = 68.dp

/**
 * 列表底部需要留出的空间。
 *
 * 窄屏：悬浮胶囊高度（68dp）+ 胶囊与最后一张卡片之间的呼吸间距（8dp）+ 系统导航区；
 * 宽屏/无底部导航：只让系统导航区 + 原有 8dp 间距。
 */
@Composable
fun rememberListBottomInset(): Dp {
    val nav = rememberSystemNav()
    return nav.bottomSpace + if (LocalFloatingNavBar.current) FloatingNavBarHeight + 8.dp else 8.dp
}

/** 系统导航方式：全面屏手势 / 经典三键 */
enum class SystemNavMode { Gesture, ThreeButton }

/**
 * 系统导航区的实测结果。
 *
 * @param inset 系统导航区实际占用的高度（手势条或三键按钮条）
 * @param breathing 与系统导航区之间额外留出的呼吸间距
 */
@Immutable
data class SystemNavState(
    val mode: SystemNavMode,
    val inset: Dp,
    val breathing: Dp
) {
    /** 底部需要让出的总高度：inset + breathing */
    val bottomSpace: Dp get() = inset + breathing

    val label: String
        get() = if (mode == SystemNavMode.ThreeButton) "经典导航键" else "全面屏手势"

    val detail: String
        get() = buildString {
            append(label)
            append(" · 底部让出 ")
            append(inset.value.toInt())
            append(" dp")
            if (mode == SystemNavMode.ThreeButton) {
                append("（三键条）")
            } else if (inset > 0.dp) {
                append("（手势条）")
            } else {
                // 少数 ROM 在手势模式下不上报高度，此处只按呼吸间距让位
                append("（手势区未上报，按安全间距处理）")
            }
        }
}

/**
 * 读取当前系统导航方式。
 *
 * 判别依据是 `tappableElement`（可点按的导航区）：三键模式的按钮条恒有高度，
 * 手势模式恒为 0；比读 `Settings.Secure` 的 `navigation_mode` 稳，也不用额外权限
 * （那个键在不同 ROM 上取值和含义都不一样，且属于系统私有约定）。
 *
 * 这里用的是 insets 本身，所以用户重启后切换导航方式、折叠屏形态变化、
 * 分屏窗口变高变矮都会自动重新计算，不需要监听广播。
 */
@Composable
fun rememberSystemNav(): SystemNavState {
    val density = LocalDensity.current
    val tappablePx = WindowInsets.tappableElement.getBottom(density)
    val navPx = WindowInsets.navigationBars.getBottom(density)

    return remember(density, tappablePx, navPx) {
        val threeButton = tappablePx > 0
        val inset = with(density) { maxOf(tappablePx, navPx).toDp() }
        SystemNavState(
            mode = if (threeButton) SystemNavMode.ThreeButton else SystemNavMode.Gesture,
            // 手势模式下个别 ROM 会把手势条高度也报进 navigationBars，直接采用
            inset = inset,
            // 三键条本身就是一条实心区域，贴太近会显得拥挤；手势条更「空」，
            // 需要更大的间距才不会压在指示条上
            breathing = if (threeButton) 8.dp else 12.dp
        )
    }
}
