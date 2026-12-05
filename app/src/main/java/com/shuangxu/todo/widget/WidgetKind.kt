package com.shuangxu.todo.widget

import android.appwidget.AppWidgetProvider
import com.shuangxu.todo.R

/**
 * 三种桌面小组件的元信息。布局、可显示行数、时间显示粒度都从这里取，
 * 数据层 / 刷新层 / 各 Provider 共用同一份定义，避免三处各写一份而走样。
 */
enum class WidgetKind(
    val key: String,
    val layoutRes: Int,
    val rows: Int,
    /** 窄布局用精简时间（08:00 / 明天 / 12/8），避免把标题挤没 */
    val compactTime: Boolean
) {
    SMALL("small", R.layout.widget_small, 2, true),
    MEDIUM("medium", R.layout.widget_medium, 3, true),
    LARGE("large", R.layout.widget_large, 7, false);

    val providerClass: Class<out AppWidgetProvider>
        get() = when (this) {
            SMALL -> SmallWidgetProvider::class.java
            MEDIUM -> MediumWidgetProvider::class.java
            LARGE -> LargeWidgetProvider::class.java
        }
}
