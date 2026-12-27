package com.shuangxu.todo.data

import com.shuangxu.todo.util.dayKey
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar
import java.util.UUID

/**
 * 长期任务拆解出的一步「里程碑」。
 *
 * 每个里程碑可以单独勾选完成；长期任务的全部里程碑都完成时，任务本身随之完成。
 * [done] / [doneAt] 记录这一步是否已经达成以及达成时间。
 */
data class Milestone(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val done: Boolean = false,
    val doneAt: Long = 0L
)

/**
 * 一条待办事项。
 *
 * @param dueAt 截止/单点时间(毫秒时间戳), 0 表示无时间
 * @param startAt 时间段开始时间, 0 表示不使用时间段
 * @param endAt 时间段结束时间
 * @param allDay 是否为全天时间段
 * @param priority 0=高 1=中 2=低
 * @param reminderMinutes 提前提醒分钟数, -1=不提醒, 0=准时
 * @param repeatRule none/daily/weekly/monthly/workday
 * @param tags 标签列表
 * @param pinned 是否置顶显示
 * @param kind 任务类型: task=普通事项 longterm=长期任务 habit=打卡任务
 * @param spanStartDay 长期/打卡任务的起始日（当天 0 点），0 表示未设置
 * @param spanEndDay 长期/打卡任务的结束日（当天 0 点），0 表示不设结束
 * @param checkIns 打卡任务已打卡日期，格式 yyyy-MM-dd
 * @param remindMinuteOfDay 打卡任务的每日提醒时间（当天第几分钟 0..1439），null 表示不提醒
 * @param alarmStyle 历史字段：旧版本区分 notification=普通通知 / alarm=系统闹钟；新版本所有事项提醒
 *                   统一与系统闹钟联动，该字段仅用于兼容旧数据，不再影响调度与提醒方式
 * @param milestones 长期任务的里程碑拆解，可逐项勾选完成；可空用于兼容旧版本数据（缺失时为 null）
 *
 * 注意：kind / checkIns / milestones 声明为可空是为了兼容旧版本数据 ——
 * Gson 走 Unsafe 分配对象，JSON 里缺字段时会把引用类型写成 null，
 * 而不是使用 Kotlin 的默认值。对外统一用 [taskKind] / [checkInList] / [milestoneList] 访问。
 */
data class Todo(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val note: String = "",
    val dueAt: Long = 0L,
    val startAt: Long = 0L,
    val endAt: Long = 0L,
    val allDay: Boolean = false,
    val done: Boolean = false,
    /** 0=高 1=中 2=低（兼容旧数据：旧 0/1/2 视为普通/重要/紧急，仅显示色不同） */
    val priority: Int = 1,
    val reminderMinutes: Int = -1,
    val repeatRule: String = "none",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val doneAt: Long = 0L,
    val kind: String? = null,
    val spanStartDay: Long = 0L,
    val spanEndDay: Long = 0L,
    val checkIns: List<String>? = null,
    val remindMinuteOfDay: Int? = null,
    val alarmStyle: String? = null,
    val milestones: List<Milestone>? = null
) {
    // ------------------------------------------------------------------ 类型

    /** 归一化后的任务类型，旧数据没有该字段时按普通事项处理 */
    val taskKind: String
        get() = when (kind) {
            KIND_LONGTERM -> KIND_LONGTERM
            KIND_HABIT -> KIND_HABIT
            else -> KIND_TASK
        }

    val isLongTerm: Boolean get() = taskKind == KIND_LONGTERM
    val isHabit: Boolean get() = taskKind == KIND_HABIT

    // ------------------------------------------------------------------ 时间

    val isOverdue: Boolean
        get() = !done && !isHabit && dueAt > 0L && dueAt < System.currentTimeMillis()

    val isToday: Boolean
        get() {
            if (isHabit) return true
            if (isLongTerm) return isSpanActive
            val time = if (startAt > 0L) startAt else dueAt
            if (time <= 0L) return false
            val today = Calendar.getInstance()
            val target = Calendar.getInstance().apply { timeInMillis = time }
            return today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        }

    /** 用于排序与显示的主时间 */
    val primaryTime: Long
        get() = when {
            isLongTerm -> spanStartDay
            isHabit -> 0L
            startAt > 0L -> startAt
            else -> dueAt
        }

    /** 「今日」列表是否展示：长期任务一旦开始就一直跟到完成为止，打卡任务每天出现 */
    val showInToday: Boolean
        get() = when {
            done -> false
            isHabit -> spanEndDay <= 0L || startOfDay(System.currentTimeMillis()) <= spanEndDay
            isLongTerm -> spanStartDay > 0L && startOfDay(System.currentTimeMillis()) >= spanStartDay
            else -> dueAt == 0L || isToday || isOverdue
        }

    /** 打卡期已过 */
    val isHabitEnded: Boolean
        get() = isHabit && spanEndDay > 0L && startOfDay(System.currentTimeMillis()) > spanEndDay

    // ------------------------------------------------------------------ 每日提醒

    /** 打卡提醒时间：当天第几分钟，-1 表示不提醒（旧数据缺该字段时按不提醒处理） */
    val habitRemindMinute: Int get() = remindMinuteOfDay ?: -1

    val hasHabitReminder: Boolean get() = isHabit && habitRemindMinute in 0..1439

    // ------------------------------------------------------------------ 提醒方式

    /** 这条事项是否用「系统闹钟」方式响铃（而不是普通通知） */
    val isSystemAlarm: Boolean get() = alarmStyle == ALARM_CLOCK

    /** 归一化后的提醒方式，旧数据没有该字段时按通知处理 */
    val alarmStyleOrDefault: String get() = if (isSystemAlarm) ALARM_CLOCK else ALARM_NOTIFICATION

    /**
     * 这条事项到点后是否真的有提醒。
     * 打卡任务走自己的「每日提醒」，长期任务没有单点时间，都不进这里的调度。
     */
    val hasTimedReminder: Boolean
        get() = !done && !isHabit && !isLongTerm && reminderMinutes >= 0 && primaryTime > 0L

    /** 20:00 形式的提醒时间文案 */
    val habitRemindText: String
        get() {
            val m = habitRemindMinute
            if (m !in 0..1439) return ""
            return "%02d:%02d".format(m / 60, m % 60)
        }

    // ------------------------------------------------------------------ 长期任务

    /** 周期总天数（含首尾），未设置结束日时为 0 */
    val spanTotalDays: Int
        get() = if (spanStartDay > 0L && spanEndDay >= spanStartDay) {
            ((spanEndDay - spanStartDay) / 86_400_000L).toInt() + 1
        } else 0

    /** 今天是周期里的第几天（从 1 开始，未开始为 0） */
    val spanDayIndex: Int
        get() {
            if (spanStartDay <= 0L) return 0
            val diff = ((startOfDay(System.currentTimeMillis()) - spanStartDay) / 86_400_000L).toInt()
            if (diff < 0) return 0
            return if (spanTotalDays > 0) (diff + 1).coerceAtMost(spanTotalDays) else diff + 1
        }

    /** 距结束还有几天（含今天，已结束为 0） */
    val spanDaysLeft: Int
        get() {
            if (spanEndDay <= 0L) return -1
            val diff = ((spanEndDay - startOfDay(System.currentTimeMillis())) / 86_400_000L).toInt()
            return diff.coerceAtLeast(0)
        }

    /** 今天是否落在周期内 */
    val isSpanActive: Boolean
        get() {
            if (spanStartDay <= 0L) return false
            val today = startOfDay(System.currentTimeMillis())
            return today >= spanStartDay && (spanEndDay <= 0L || today <= spanEndDay)
        }

    /** 周期已过、但任务还没完成 */
    val isSpanOverdue: Boolean
        get() = isLongTerm && !done && spanEndDay > 0L && startOfDay(System.currentTimeMillis()) > spanEndDay

    /** 周期进度 0f..1f；未开始 0，已结束 1 */
    val spanProgress: Float
        get() {
            if (spanStartDay <= 0L) return 0f
            val today = startOfDay(System.currentTimeMillis())
            if (today <= spanStartDay) return if (today == spanStartDay) 1f / (spanTotalDays.coerceAtLeast(1)) else 0f
            if (spanEndDay <= 0L) return 0f
            if (today >= spanEndDay) return 1f
            val total = (spanEndDay - spanStartDay).coerceAtLeast(1L)
            return ((today - spanStartDay).toFloat() / total).coerceIn(0f, 1f)
        }

    // ------------------------------------------------------------------ 里程碑

    /** 归一化后的里程碑列表（旧数据没有该字段时为空） */
    val milestoneList: List<Milestone> get() = milestones?.filterNotNull() ?: emptyList()

    /** 是否带有可逐项完成的里程碑拆解（只对长期任务生效） */
    val hasMilestones: Boolean get() = isLongTerm && milestoneList.isNotEmpty()

    val milestoneDoneCount: Int get() = milestoneList.count { it.done }

    /** 里程碑完成比例 0f..1f；没有里程碑时为 0 */
    val milestoneProgress: Float
        get() {
            val list = milestoneList
            return if (list.isEmpty()) 0f else list.count { it.done }.toFloat() / list.size
        }

    val allMilestonesDone: Boolean
        get() = milestoneList.let { it.isNotEmpty() && it.all { m -> m.done } }

    /**
     * 勾选 / 取消某一个里程碑。
     * 全部里程碑完成 → 长期任务自身随之完成（done=true, doneAt=完成时刻）；
     * 在已完成状态下取消任一步 → 任务回到未完成，重新出现在今日页。
     * 找不到对应 id 时原样返回。
     */
    fun toggleMilestone(milestoneId: String, now: Long = System.currentTimeMillis()): Todo {
        val list = milestoneList
        if (list.none { it.id == milestoneId }) return this
        val next = list.map { m ->
            if (m.id == milestoneId) {
                m.copy(done = !m.done, doneAt = if (m.done) 0L else now)
            } else {
                m
            }
        }
        val allDone = next.isNotEmpty() && next.all { it.done }
        return copy(
            milestones = next,
            done = allDone,
            doneAt = when {
                allDone -> if (done && doneAt > 0L) doneAt else now
                else -> 0L
            }
        )
    }

    // ------------------------------------------------------------------ 打卡

    val checkInList: List<String> get() = checkIns ?: emptyList()

    private val checkInSet: Set<String> get() = checkInList.toSet()

    val isCheckedInToday: Boolean get() = dayKey(System.currentTimeMillis()) in checkInSet

    /** 累计打卡次数 */
    val habitTotal: Int get() = checkInList.size

    /**
     * 连续打卡天数。今天还没打卡时从昨天往前数，
     * 这样「早上打开应用」看到的是昨天为止攒下的连续天数，而不是被清零。
     */
    val habitStreak: Int
        get() {
            val set = checkInSet
            if (set.isEmpty()) return 0
            val cal = Calendar.getInstance()
            if (dayKey(cal.timeInMillis) !in set) {
                cal.add(Calendar.DAY_OF_MONTH, -1)
            }
            var streak = 0
            while (set.contains(dayKey(cal.timeInMillis))) {
                streak++
                cal.add(Calendar.DAY_OF_MONTH, -1)
            }
            return streak
        }

    /** 切换今天的打卡状态 */
    fun toggleCheckIn(today: Long = System.currentTimeMillis()): Todo {
        val key = dayKey(today)
        val set = checkInList.toMutableList()
        if (key in set) set.remove(key) else set.add(key)
        return copy(checkIns = set.sorted())
    }

    /** 该事项是否出现在指定日期（日历页用） */
    fun occursOn(dayStart: Long): Boolean = when {
        isLongTerm -> spanStartDay > 0L && dayStart >= spanStartDay &&
            (spanEndDay <= 0L || dayStart <= spanEndDay)
        isHabit -> occursOnDay == dayStart
        else -> primaryTime > 0L && startOfDay(primaryTime) == dayStart
    }

    /** 打卡任务在日历里落在哪一天（开始日，未设置则创建日） */
    val occursOnDay: Long
        get() = startOfDay(if (spanStartDay > 0L) spanStartDay else createdAt)

    companion object {
        const val KIND_TASK = "task"
        const val KIND_LONGTERM = "longterm"
        const val KIND_HABIT = "habit"

        /** 提醒方式：普通通知（默认） */
        const val ALARM_NOTIFICATION = "notification"

        /** 提醒方式历史值：新版本所有提醒统一联动系统闹钟 */
        const val ALARM_CLOCK = "alarm"
    }
}
