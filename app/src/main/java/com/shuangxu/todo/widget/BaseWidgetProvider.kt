package com.shuangxu.todo.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.shuangxu.todo.util.AppLog

/**
 * 三种尺寸共用的 AppWidgetProvider 基类。
 *
 * 关键点：
 * - 所有推送都走 [WidgetDataHelper.update]，内部有 try/catch 与兜底布局；
 * - 补上 onAppWidgetOptionsChanged（拉伸/改尺寸后立即重排，不然会一直是旧尺寸的内容）；
 * - onEnabled / onDeleted 记账，方便在导出的日志里看到「什么时候加的、什么时候删的」。
 */
abstract class BaseWidgetProvider : AppWidgetProvider() {

    abstract val kind: WidgetKind

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext
        AppLog.i("Widget", "${kind.key}.onUpdate ids=${appWidgetIds.toList()}")
        WidgetDataHelper.update(app, appWidgetManager, kind, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val minW = newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val minH = newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        AppLog.d("Widget", "${kind.key}.onAppWidgetOptionsChanged id=$appWidgetId ${minW}x$minH dp")
        WidgetDataHelper.update(context.applicationContext, appWidgetManager, kind, intArrayOf(appWidgetId))
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        AppLog.i("Widget", "${kind.key}.onEnabled 第一个实例被添加，立即刷新")
        WidgetRefresh.updateAll(context.applicationContext, "新增 ${kind.key}")
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        AppLog.i("Widget", "${kind.key}.onDeleted ids=${appWidgetIds.toList()}")
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetDataHelper.ACTION_TOGGLE) {
            WidgetActionReceiver.handle(context, intent)
        }
    }
}
