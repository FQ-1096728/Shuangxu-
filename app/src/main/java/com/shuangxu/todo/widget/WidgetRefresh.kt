package com.shuangxu.todo.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import com.shuangxu.todo.util.AppLog

/**
 * 小组件刷新入口。
 *
 * 早期版本是「发一个广播 → 自己的 Receiver 收到 → 再发 APPWIDGET_UPDATE」，
 * 链路长且依赖后台广播投递，MIUI 上容易被延迟或吞掉，表现出来就是「数据改了桌面不动」。
 * 现在直接拿 AppWidgetManager 同步推送，进程内一次搞定。
 *
 * 省电上的两条约定：
 * 1. 桌面上没有小组件时**立刻返回且不写日志**——亮屏、主题变化这类广播很频繁，
 *    之前每个广播都会走三次 getAppWidgetIds 并落一行日志，纯属白耗。
 * 2. 系统广播（亮屏等）可能连着来好几条，用 [minIntervalMs] 合并成一次；
 *    数据变化走 [request] 不受限制，必须实时。
 */
object WidgetRefresh {

    /** 上一次「限流类」刷新的时刻（elapsedRealtime，不受改系统时间影响） */
    private var lastThrottledAt = 0L

    /** 数据变化 → 立刻刷新。所有调用方（仓储 / 设置 / 小组件交互）都走这里 */
    fun request(context: Context) = updateAll(context, "数据变化")

    fun updateAll(context: Context, reason: String = "手动", minIntervalMs: Long = 0L) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app) ?: return

        if (minIntervalMs > 0L) {
            val now = SystemClock.elapsedRealtime()
            synchronized(this) {
                if (now - lastThrottledAt < minIntervalMs) return
                lastThrottledAt = now
            }
        }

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
        // 没有小组件是常态，别为它写一行日志（每次打开日志文件都是一次磁盘 IO）
        if (total > 0) AppLog.d("Widget", "已刷新 $total 个小组件（$reason）")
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
