package com.shuangxu.todo.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.R
import com.shuangxu.todo.data.PreferencesRepository
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.util.formatDueTime
import java.util.Calendar

/**
 * 小组件的数据绑定与视图构建。
 *
 * 这里刻意做了两层兜底：
 * 1. 任何一步抛异常都降级到 [R.layout.widget_fallback]，小组件不会停在「正在加载…」；
 * 2. 每次构建都写一条日志（行数 / 待办数 / 进度），导出的运行日志里能直接看到
 *    小组件有没有被调用、数据是不是空的。
 */
object WidgetDataHelper {

    const val ACTION_TOGGLE = "com.shuangxu.todo.WIDGET_TOGGLE"
    const val EXTRA_TODO_ID = "todo_id"

    private val ROWS = listOf(
        R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5, R.id.row6, R.id.row7
    )
    private val CHECKS = listOf(
        R.id.check1, R.id.check2, R.id.check3, R.id.check4, R.id.check5, R.id.check6, R.id.check7
    )
    private val TASKS = listOf(
        R.id.task1, R.id.task2, R.id.task3, R.id.task4, R.id.task5, R.id.task6, R.id.task7
    )
    private val TIMES = listOf(
        R.id.time1, R.id.time2, R.id.time3, R.id.time4, R.id.time5, R.id.time6, R.id.time7
    )

    /** 第 n 行上方的分割线；第 1 行没有，用 0 占位保持下标对齐 */
    private val DIVIDERS = listOf(
        0, R.id.div2, R.id.div3, R.id.div4, R.id.div5, R.id.div6, R.id.div7
    )

    private const val FLAG_STRIKE = Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG

    // ------------------------------------------------------------------ 数据

    private fun widgetTodos(context: Context): List<Todo> {
        val prefs = PreferencesRepository.get(context).prefs.value
        return TodoRepository.get(context).todos.value
            .filter { !it.done || prefs.widgetShowDone }
            .sortedWith(
                compareByDescending<Todo> { it.pinned }
                    .thenBy { it.done }
                    .thenBy { if (it.primaryTime == 0L) Long.MAX_VALUE else it.primaryTime }
            )
    }

    // ------------------------------------------------------------------ 构建

    fun build(context: Context, kind: WidgetKind): RemoteViews {
        val views = RemoteViews(context.packageName, kind.layoutRes)

        val all = TodoRepository.get(context).todos.value
        val items = widgetTodos(context).take(kind.rows)
        val remaining = items.count { !it.done }

        views.setTextViewText(R.id.widget_title, "待办")
        // 副标题放日期：小组件上「今天几号」比「霜序」有用得多，也贴近 HyperOS 的日期式标题
        views.setTextViewText(R.id.widget_sub, dateLabel(kind))
        views.setTextViewText(
            R.id.widget_count,
            when {
                all.isEmpty() -> "暂无"
                remaining == 0 -> "全部完成"
                kind == WidgetKind.SMALL -> "$remaining 项"
                else -> "还剩 $remaining 项"
            }
        )

        val doneCount = all.count { it.done }
        val progress = if (all.isEmpty()) 0 else doneCount * 100 / all.size
        views.setProgressBar(R.id.widget_progress, 100, progress, false)

        views.setViewVisibility(R.id.widget_empty, if (items.isEmpty()) View.VISIBLE else View.GONE)

        views.setOnClickPendingIntent(R.id.widget_add, openApp(context, openAdd = true, requestBase = 100))
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, openAdd = false, requestBase = 101))

        bindRows(context, views, kind, items)

        AppLog.d(
            "Widget",
            "构建 ${kind.key}：展示 ${items.size}/${kind.rows} 行，待办合计 ${all.size}，" +
                "未完成 $remaining，进度 $progress%"
        )
        return views
    }

    private fun bindRows(context: Context, views: RemoteViews, kind: WidgetKind, items: List<Todo>) {
        val textPrimary = ContextCompat.getColor(context, R.color.widget_text_primary)
        val textSecondary = ContextCompat.getColor(context, R.color.widget_text_secondary)
        val accent = ContextCompat.getColor(context, R.color.widget_accent)
        val danger = ContextCompat.getColor(context, R.color.widget_danger)

        for (index in 0 until kind.rows) {
            val todo = items.getOrNull(index)
            // 分割线跟着下面那行走：末行被隐藏时，不留下一条悬空的线
            if (index > 0) {
                views.setViewVisibility(
                    DIVIDERS[index],
                    if (todo == null) View.GONE else View.VISIBLE
                )
            }
            if (todo == null) {
                views.setViewVisibility(ROWS[index], View.GONE)
                continue
            }
            views.setViewVisibility(ROWS[index], View.VISIBLE)
            views.setTextViewText(TASKS[index], todo.title.ifBlank { "未命名事项" })
            views.setTextViewText(TIMES[index], timeLabel(todo, kind.compactTime))
            views.setImageViewResource(
                CHECKS[index],
                if (todo.done) R.drawable.ic_widget_checked else R.drawable.ic_widget_checkbox
            )
            views.setInt(TASKS[index], "setPaintFlags", if (todo.done) FLAG_STRIKE else Paint.ANTI_ALIAS_FLAG)
            // 已完成压暗、逾期用警示色：不用点开就能看出哪件已经晚了
            views.setTextColor(TASKS[index], if (todo.done) textSecondary else textPrimary)
            views.setTextColor(
                TIMES[index],
                when {
                    todo.done -> textSecondary
                    todo.isOverdue -> danger
                    else -> accent
                }
            )

            // 勾选框：切换完成状态；整行：打开应用
            views.setOnClickPendingIntent(CHECKS[index], toggle(context, todo.id, kind, index))
            views.setOnClickPendingIntent(ROWS[index], openApp(context, openAdd = false, requestBase = 200 + index))
        }
    }

    /** 头部副标题：「12月12日 星期六」，小尺寸只留日期 */
    private fun dateLabel(kind: WidgetKind): String {
        val pattern = if (kind == WidgetKind.SMALL) "M月d日" else "M月d日 EEEE"
        return runCatching {
            java.text.SimpleDateFormat(pattern, java.util.Locale.CHINA)
                .format(java.util.Date())
        }.getOrDefault("")
    }


    private fun timeLabel(todo: Todo, compact: Boolean): String {
        // 打卡 / 长期任务在桌面上只需要最短的一句话：今天打了没、还剩几天
        if (todo.isHabit) {
            val streak = if (todo.habitStreak > 0) " · 连续${todo.habitStreak}天" else ""
            return if (todo.isCheckedInToday) "已打卡$streak" else "打卡$streak"
        }
        if (todo.isLongTerm) {
            val day = if (todo.spanTotalDays > 0 && todo.spanDayIndex > 0) {
                "第${todo.spanDayIndex}/${todo.spanTotalDays}天"
            } else if (todo.spanDayIndex > 0) {
                "第${todo.spanDayIndex}天"
            } else {
                ""
            }
            val left = todo.spanDaysLeft
            return when {
                todo.isSpanOverdue -> "已结束"
                left >= 0 && day.isNotBlank() -> "$day · 剩${left}天"
                left >= 0 -> "剩${left}天"
                else -> day
            }
        }
        if (todo.allDay && todo.startAt > 0L) return "全天"
        val time = todo.primaryTime
        if (time <= 0L) return ""
        if (!compact) return formatDueTime(time)

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = time }
        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        return when (dayDiff(now, target)) {
            0L -> String.format(
                "%02d:%02d",
                target.get(Calendar.HOUR_OF_DAY),
                target.get(Calendar.MINUTE)
            )
            1L -> "明天"
            -1L -> "昨天"
            else -> if (sameYear) {
                "${target.get(Calendar.MONTH) + 1}/${target.get(Calendar.DAY_OF_MONTH)}"
            } else {
                "${target.get(Calendar.YEAR)}/${target.get(Calendar.MONTH) + 1}"
            }
        }
    }

    private fun dayDiff(now: Calendar, target: Calendar): Long {
        val a = now.clone() as Calendar
        val b = target.clone() as Calendar
        listOf(a, b).forEach {
            it.set(Calendar.HOUR_OF_DAY, 0)
            it.set(Calendar.MINUTE, 0)
            it.set(Calendar.SECOND, 0)
            it.set(Calendar.MILLISECOND, 0)
        }
        return (b.timeInMillis - a.timeInMillis) / 86_400_000L
    }

    // ------------------------------------------------------------------ PendingIntent

    private fun openApp(context: Context, openAdd: Boolean, requestBase: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openAdd) putExtra("open_add", true)
        }
        return PendingIntent.getActivity(
            context,
            requestBase,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun toggle(context: Context, todoId: String, kind: WidgetKind, index: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_TOGGLE
            putExtra(EXTRA_TODO_ID, todoId)
        }
        return PendingIntent.getBroadcast(
            context,
            (kind.ordinal + 1) * 100 + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // ------------------------------------------------------------------ 推送

    /**
     * 把某个尺寸的最新内容推给所有实例。
     *
     * 注意一个很容易踩的坑：`build()` 只是把「要设置什么」记录下来，真正的布局解析
     * 发生在**桌面进程**里（launcher 调用 RemoteViews.apply）。所以 build 成功
     * 不代表桌面上就能显示——布局里一旦出现 RemoteViews 白名单之外的类
     * （例如 `<View>`），异常会在 launcher 里抛出，应用这边完全看不到，
     * 表现就是「添加了但一片空白」。
     *
     * 因此这里在首次推送某个尺寸时，先在本地真实 apply 一次做校验：
     * 通过才推送，不通过就直接降级到兜底布局并写明确原因。
     */
    fun update(context: Context, manager: AppWidgetManager, kind: WidgetKind, ids: IntArray) {
        if (ids.isEmpty()) return
        val views = buildVerified(context, kind)
        runCatching { manager.updateAppWidget(ids, views) }
            .onFailure { AppLog.e("Widget", "updateAppWidget(${kind.key}) 失败", it) }
    }

    /** 本进程内已经确认可以被 RemoteViews 解析的尺寸，避免每次刷新都重复校验 */
    private val verifiedKinds = HashSet<WidgetKind>()

    /** 已确认布局非法（本进程内不再重试，直接用兜底卡片） */
    private val brokenKinds = HashSet<WidgetKind>()

    private fun buildVerified(context: Context, kind: WidgetKind): RemoteViews {
        if (kind in brokenKinds) return fallback(context)

        val views = try {
            build(context, kind)
        } catch (t: Throwable) {
            brokenKinds += kind
            AppLog.e("Widget", "构建 ${kind.key} 失败，降级为兜底布局", t)
            return fallback(context)
        }

        if (kind in verifiedKinds) return views

        return try {
            // 真正走一遍解析链路，等价于桌面端的那一次 inflate
            views.apply(context, FrameLayout(context))
            verifiedKinds += kind
            AppLog.d("Widget", "${kind.key} 布局校验通过，可以正常显示")
            views
        } catch (t: Throwable) {
            brokenKinds += kind
            AppLog.e(
                "Widget",
                "${kind.key} 布局无法被 RemoteViews 解析，已降级为兜底卡片：${rootCause(t)}",
                t
            )
            fallback(context)
        }
    }

    /** 只取根因那一句，日志里比整串 Caused by 更好读 */
    private fun rootCause(t: Throwable): String {
        var cause: Throwable = t
        while (cause.cause != null && cause.cause !== cause) cause = cause.cause!!
        return cause.message ?: cause.javaClass.simpleName
    }

    private fun fallback(context: Context): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_fallback).apply {
            setOnClickPendingIntent(R.id.widget_root, openApp(context, openAdd = false, requestBase = 101))
        }

    /** 设置页「小组件自检」用：真实构建一次并走一遍解析链路，结果同时写进日志 */
    fun selfCheck(context: Context): String {
        val report = StringBuilder()
        // 自检要反映「此刻」的真实状态，不能吃首次推送时的缓存结论
        verifiedKinds.clear()
        brokenKinds.clear()
        WidgetKind.values().forEach { kind ->
            try {
                val views = build(context, kind)
                // 真正走一次 RemoteViews 解析，能发现只在运行期才暴露的布局问题
                views.apply(context, FrameLayout(context))
                report.append("${kind.key} 布局：正常\n")
            } catch (t: Throwable) {
                AppLog.e("Widget", "自检失败 ${kind.key}", t)
                report.append("${kind.key} 布局：失败（${t.javaClass.simpleName}）\n")
            }
        }
        val manager = AppWidgetManager.getInstance(context)
        WidgetKind.values().forEach { kind ->
            val ids = manager?.getAppWidgetIds(ComponentName(context, kind.providerClass))
            report.append("桌面上已添加 ${kind.key}：${ids?.size ?: 0} 个\n")
        }
        val text = report.toString().trim()
        AppLog.i("Widget", "自检结果\n$text")
        return text
    }
}
