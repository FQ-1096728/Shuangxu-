package com.shuangxu.todo.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** 系统「 removes animations / 动画缩放关闭」 */
val LocalReduceMotion = compositionLocalOf { false }

/** 系统「减少透明度 / 高对比度」——玻璃改为更实、更可辨的填充 */
val LocalReduceTransparency = compositionLocalOf { false }

/** 系统高对比度文本 */
val LocalHighContrast = compositionLocalOf { false }

/**
 * 读取系统无障碍偏好。
 * Android 没有与 iOS 完全同名的「减弱透明度」开关，这里以高对比度与颜色反转推导，
 * 保证在开启了无障碍增强时玻璃不会牺牲文字可读性。
 */
@Composable
fun rememberAccessibilityPrefs(): Triple<Boolean, Boolean, Boolean> {
    val context = LocalContext.current
    return remember(context) {
        val resolver = context.contentResolver
        val reduceMotion = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
                Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f) == 0f
        }.getOrDefault(false)

        val highContrast = runCatching {
            Settings.Secure.getInt(resolver, "high_text_contrast_enabled", 0) == 1
        }.getOrDefault(false)
        val reduceTransparency = highContrast || runCatching {
            Settings.Global.getInt(resolver, "accessibility_display_inversion_enabled", 0) == 1
        }.getOrDefault(false)

        Triple(reduceMotion, reduceTransparency, highContrast)
    }
}
