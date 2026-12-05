package com.shuangxu.todo.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ms
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun formatDueTime(dueAt: Long): String {
    if (dueAt <= 0L) return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = dueAt }
    val dayDiff = ((startOfDay(dueAt) - startOfDay(now.timeInMillis)) / 86_400_000L).toInt()
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(target.time)
    return when (dayDiff) {
        0 -> "今天 $time"
        1 -> "明天 $time"
        -1 -> "昨天 $time"
        else -> "${target.get(Calendar.MONTH) + 1}月${target.get(Calendar.DAY_OF_MONTH)}日 $time"
    }
}

fun formatFullDate(ms: Long): String =
    SimpleDateFormat("yyyy年M月d日 EEEE", Locale.CHINA).format(java.util.Date(ms))

fun formatShortDate(ms: Long): String =
    SimpleDateFormat("M月d日", Locale.getDefault()).format(java.util.Date(ms))

/** 下午8:00 形式的时间 */
fun formatChineseTime(ms: Long): String {
    if (ms <= 0L) return ""
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
    val prefix = if (cal.get(Calendar.AM_PM) == Calendar.AM) "上午" else "下午"
    return "$prefix$hour12:$minute"
}

/** 12月4日，周五 */
fun formatDateFull(ms: Long): String {
    if (ms <= 0L) return ""
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    val week = listOf("", "周日", "周一", "周二", "周三", "周四", "周五", "周六")
    return "${cal.get(Calendar.MONTH) + 1}月${cal.get(Calendar.DAY_OF_MONTH)}日，${week[cal.get(Calendar.DAY_OF_WEEK)]}"
}

/** 今天 / 明天 / 昨天 / 日期 */
fun formatDayLabel(ms: Long): String {
    if (ms <= 0L) return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = ms }
    val diff = ((startOfDay(ms) - startOfDay(now.timeInMillis)) / 86_400_000L).toInt()
    return when (diff) {
        0 -> "今天"
        1 -> "明天"
        -1 -> "昨天"
        else -> "${target.get(Calendar.MONTH) + 1}月${target.get(Calendar.DAY_OF_MONTH)}日"
    }
}

/** 时间段持续时长描述 */
fun formatDuration(start: Long, end: Long): String {
    if (start <= 0L || end <= start) return ""
    val minutes = ((end - start) / 60_000L).toInt()
    return if (minutes < 60) "持续时间: $minutes 分钟"
    else {
        val h = minutes / 60
        val m = minutes % 60
        "持续时间: ${if (m == 0) "$h 小时" else "$h 小时 $m 分钟"}"
    }
}

fun isSameDay(a: Long, b: Long): Boolean = startOfDay(a) == startOfDay(b)

/** 按天编号的键，用来记录打卡日期（不受时区/夏令时影响，直接比较字符串即可） */
fun dayKey(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return "%04d-%02d-%02d".format(
        Locale.US,
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH)
    )
}

/** 10月8日 – 11月6日 形式的日期区间；结束日缺失时返回「10月8日 起」 */
fun formatSpanRange(start: Long, end: Long): String {
    if (start <= 0L) return ""
    if (end <= 0L) return "${formatShortDate(start)} 起"
    val a = Calendar.getInstance().apply { timeInMillis = start }
    val b = Calendar.getInstance().apply { timeInMillis = end }
    val sameYear = a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
    val left = if (sameYear && a.get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR)) {
        formatShortDate(start)
    } else {
        "${a.get(Calendar.YEAR)}年${formatShortDate(start)}"
    }
    return "$left – ${formatShortDate(end)}"
}

/** 快捷日期选项返回的时间戳 */
fun quickDueAt(type: String): Long {
    val cal = Calendar.getInstance()
    return when (type) {
        "today" -> cal.apply { set(Calendar.HOUR_OF_DAY, 18); set(Calendar.MINUTE, 0) }.timeInMillis
        "tomorrow" -> cal.apply { add(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0) }.timeInMillis
        "weekend" -> cal.apply {
            while (get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY) add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0)
        }.timeInMillis
        "nextweek" -> cal.apply { add(Calendar.WEEK_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0) }.timeInMillis
        else -> 0L
    }
}
