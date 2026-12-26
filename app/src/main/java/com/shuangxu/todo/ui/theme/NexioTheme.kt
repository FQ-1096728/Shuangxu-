package com.shuangxu.todo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * NexioUI 使用文档（4.1）规定的文字样式阶梯。
 *
 * 所有页面与自绘组件只取这里的样式（或其中的 fontSize / lineHeight），
 * 不再在调用点散写 `fontSize = x.sp`；改一处即可全局统一。
 */
@Immutable
data class NexioTextStyles(
    val displayLarge: TextStyle = TextStyle(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Medium),
    val displayMedium: TextStyle = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Medium),
    val headlineLarge: TextStyle = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium),
    val title1: TextStyle = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Medium),
    val title2: TextStyle = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium),
    val title3: TextStyle = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    val sectionTitle: TextStyle = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    val hero: TextStyle = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    val title4: TextStyle = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    val headline1: TextStyle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    val headline2: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    val main: TextStyle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
    val paragraph: TextStyle = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),
    val body1: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    val body2: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    val button: TextStyle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    val subtitle: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    val footnote1: TextStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    val footnote2: TextStyle = TextStyle(fontSize = 11.sp, lineHeight = 14.sp),
    /** 输入框 / 单行控件 */
    val field: TextStyle = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    /** 设置项 / 标签 */
    val label: TextStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    val caption: TextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    val micro: TextStyle = TextStyle(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium),
    /** 极小标注（导览示意图内部） */
    val nano: TextStyle = TextStyle(fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Medium),
    val tiny: TextStyle = TextStyle(fontSize = 8.sp, lineHeight = 10.sp, fontWeight = FontWeight.Medium)
)

val LocalNexioTextStyles = compositionLocalOf { NexioTextStyles() }

/** NexioUI 文档章节 4.1 的主题作用域读取入口（用法与 MaterialTheme 一致） */
object NexioTheme {
    val colorScheme: ShuangxuColors
        @Composable @ReadOnlyComposable get() = LocalShuangxuColors.current

    val textStyles: NexioTextStyles
        @Composable @ReadOnlyComposable get() = LocalNexioTextStyles.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = colorScheme.isDark
}
