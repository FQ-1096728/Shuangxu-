package com.shuangxu.todo.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.shuangxu.todo.util.AppLog

/**
 * 小组件刷新入口。
 *
 * 早期版本是「发一个广播 → 自己的 Receiver 收到 → 再发 APPWIDGET_UPDATE」，
 * 链路长且依赖后台广播投递，MIUI 上容易被延迟或吞掉，表现出来就是「数据改了桌面不动」。
 * 现在直接拿 AppWidgetManager 同步推送，进程内一次搞定。
 */
object WidgetRefresh {

    /** 数据变化 → 立刻刷新。所有调用方（仓储 / 设置 / 小组件交互）都走这里 */
    fun request(context: Context) = updateAll(context, "数据变化")

    fun updateAll(context: Context, reason: String = "手动") {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app) ?: return
        var total = 0
        WidgetKind.values().forEach { kind ->
            val ids = runCatching {
                manager.getAppWidgetIds(ComponentName(app, kind.providerClass))
            }.getOrDefault(IntArray(0))
            if (ids.isNotEmpty()) {
                total += ids.size
                WidgetDataHelper.update(app, manager, kind, ids)
            }
        }
        if (total == 0) {
            AppLog.d("Widget", "刷新跳过（$reason）：桌面上没有霜序小组件")
        } else {
            AppLog.d("Widget", "已刷新 $total 个小组件（$reason）")
        }
    }

    /** 给日志和设置页用的一句话概况 */
    fun describe(context: Context): String {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app) ?: return "无法获取 AppWidgetManager"
        val parts = WidgetKind.values().map { kind ->
            val n = runCatching {
                manager.getAppWidgetIds(ComponentName(app, kind.providerClass)).size
            }.getOrDefault(0)
            "${kind.key}×$n"
        }
        return parts.joinToString(" · ")
    }
}
