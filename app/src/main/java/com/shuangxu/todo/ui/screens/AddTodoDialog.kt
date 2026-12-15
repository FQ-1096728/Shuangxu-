package com.shuangxu.todo.ui.screens

import android.app.AlarmManager
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.NexioSwitch
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatShortDate
import com.shuangxu.todo.util.formatSpanRange
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Sheet detents：半屏初始高度 / 全屏展开 / 拖到该值以下松手即关闭 */
private const val SHEET_MEDIUM = 0.58f
private const val SHEET_EXPANDED = 1f
/** 拖动时的最小高度：再往下就交给「关闭」判定 */
private const val SHEET_MIN = 0.32f

private val DEFAULT_TAGS = listOf(
    "作业", "公司", "财务", "日常", "工作",
    "学习", "生活", "健康", "家庭", "社交",
    "购物", "出行"
)
private val PRIORITIES = listOf(0 to "高优先级", 1 to "中优先级", 2 to "低优先级")
private val REPEATS = listOf("none" to "不重复", "daily" to "每天", "weekly" to "每周", "monthly" to "每月", "workday" to "工作日")

/** 面板的两种形态：写待办，或者写笔记 */
private const val MODE_TODO = "todo"
private const val MODE_NOTE = "note"

private val MODES = listOf(
    Triple(MODE_TODO, "事项", Icons.Rounded.CheckCircle),
    Triple(MODE_NOTE, "笔记", Icons.AutoMirrored.Rounded.Notes)
)

/** 新建/编辑笔记的提交数据 */
data class NoteDraft(
    val id: String? = null,
    val title: String,
    val content: String,
    val tags: List<String>,
    val pinned: Boolean
)

/** 新建/编辑事项的提交数据 */
data class TodoDraft(
    val id: String? = null,
    val title: String,
    val note: String,
    val dueAt: Long,
    val startAt: Long,
    val endAt: Long,
    val allDay: Boolean,
    val priority: Int,
    val reminderMinutes: Int,
    val repeatRule: String,
    val tags: List<String>,
    val pinned: Boolean,
    val kind: String = Todo.KIND_TASK,
    val spanStartDay: Long = 0L,
    val spanEndDay: Long = 0L,
    val checkIns: List<String> = emptyList(),
    /** 打卡任务的每日提醒时间（当天第几分钟），-1 表示不提醒 */
    val remindMinuteOfDay: Int = -1,
    /** 提醒方式：通知 / 系统闹钟 */
    val alarmStyle: String = Todo.ALARM_NOTIFICATION
)

/** 任务类型选项：单次 / 长期 / 打卡 */
private val KINDS = listOf(
    Triple(Todo.KIND_TASK, "单次", Icons.Rounded.CheckCircle),
    Triple(Todo.KIND_LONGTERM, "长期", Icons.Rounded.DateRange),
    Triple(Todo.KIND_HABIT, "打卡", Icons.Rounded.EventAvailable)
)

/** 打卡提醒快捷时间：文案 to 当天第几分钟 */
private val REMIND_PRESETS = listOf(
    "不提醒" to -1,
    "08:00" to 8 * 60,
    "12:00" to 12 * 60,
    "20:00" to 20 * 60,
    "22:00" to 22 * 60
)

/** 长期任务周期快捷选项：相对开始日的天数偏移 */
private val SPAN_PRESETS = listOf("1 周" to 6, "1 月" to 29, "3 月" to 89, "1 年" to 364)

/**
 * 从底部升起的新建事项面板，对照参考图实现：
 * 标题 / 备注 / 事项分级 / 时间与提醒 / 重复 / 标签 / 置顶显示。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTodoDialog(
    initial: Todo? = null,
    initialNote: Note? = null,
    /** 从「霜记」页进来时直接落在笔记形态 */
    startInNote: Boolean = false,
    customTags: List<String> = emptyList(),
    onAddCustomTag: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (TodoDraft) -> Unit,
    onConfirmNote: (NoteDraft) -> Unit = {}
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    // 系统闹钟依赖「闹钟与提醒」权限。这里只负责把状态说清楚，授权引导统一放在设置页
    val context = LocalContext.current
    val exactAlarmReady = remember {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }

    // 带着一条笔记进来就是笔记形态，否则从「事项」开始
    var mode by remember {
        mutableStateOf(if (initialNote != null || startInNote) MODE_NOTE else MODE_TODO)
    }
    var title by remember { mutableStateOf(initialNote?.title ?: initial?.title ?: "") }
    var note by remember { mutableStateOf(initialNote?.content ?: initial?.note ?: "") }
    var priority by remember { mutableStateOf(initial?.priority ?: 1) }
    var kind by remember { mutableStateOf(initial?.taskKind ?: Todo.KIND_TASK) }
    var spanStart by remember {
        mutableStateOf(
            when {
                initial == null -> 0L
                initial.spanStartDay > 0L -> initial.spanStartDay
                initial.isHabit -> startOfDay(initial.createdAt)
                else -> 0L
            }
        )
    }
    var spanEnd by remember { mutableStateOf(initial?.spanEndDay ?: 0L) }
    /** 打卡提醒时间：当天第几分钟，-1 = 不提醒 */
    var habitRemind by remember { mutableStateOf(initial?.habitRemindMinute ?: -1) }
    var showHabitTime by remember { mutableStateOf(false) }
    /** 提醒方式：通知 / 系统闹钟（只有单次事项用得上） */
    var alarmStyle by remember { mutableStateOf(initial?.alarmStyleOrDefault ?: Todo.ALARM_NOTIFICATION) }
    var timeSelection by remember {
        mutableStateOf(
            TimeSelection(
                dueAt = initial?.dueAt ?: 0L,
                startAt = initial?.startAt ?: 0L,
                endAt = initial?.endAt ?: 0L,
                allDay = initial?.allDay ?: false,
                reminderMinutes = initial?.reminderMinutes ?: -1,
                repeatRule = initial?.repeatRule ?: "none"
            )
        )
    }
    var selectedTags by remember { mutableStateOf(initialNote?.tags ?: initial?.tags ?: emptyList()) }
    var pinned by remember { mutableStateOf(initialNote?.pinned ?: initial?.pinned ?: false) }
    var showTimeSheet by remember { mutableStateOf<Int?>(null) }
    var showCustomTag by remember { mutableStateOf(false) }
    var customTagInput by remember { mutableStateOf("") }
    /** 正在选择哪一天：0=长期开始 1=长期结束 2=打卡开始 3=打卡结束 */
    var dayPickerTarget by remember { mutableStateOf<Int?>(null) }

    // 切换类型时把不适用的字段清干净，避免「长期任务」里还揣着一个截止时间
    fun switchKind(next: String) {
        if (kind == next) return
        kind = next
        when (next) {
            Todo.KIND_TASK -> {
                spanStart = 0L
                spanEnd = 0L
            }
            Todo.KIND_LONGTERM -> {
                timeSelection = TimeSelection()
                if (spanStart <= 0L) spanStart = startOfDay(System.currentTimeMillis())
                if (spanEnd <= 0L) spanEnd = addDays(spanStart, 6)
            }
            Todo.KIND_HABIT -> {
                timeSelection = TimeSelection()
                if (spanStart <= 0L) spanStart = startOfDay(System.currentTimeMillis())
                spanEnd = 0L
                if (habitRemind < 0) habitRemind = 20 * 60 // 默认晚上 8 点，符合「睡前打卡」的直觉
            }
        }
    }

    val spanError = kind == Todo.KIND_LONGTERM && spanStart > 0L && spanEnd > 0L && spanEnd < spanStart
    // 笔记允许没有标题（只有正文时，列表用正文首行当标题）
    val canSubmit = if (mode == MODE_NOTE) {
        title.isNotBlank() || note.isNotBlank()
    } else {
        title.isNotBlank() && !spanError &&
            (kind != Todo.KIND_LONGTERM || (spanStart > 0L && spanEnd >= spanStart))
    }

    // 提交动作：右上角确认按钮与（误触时的）键盘完成都走这里
    fun submit() {
        if (!canSubmit) return
        if (mode == MODE_NOTE) {
            onConfirmNote(
                NoteDraft(
                    id = initialNote?.id,
                    title = title.trim(),
                    content = note.trim(),
                    tags = selectedTags,
                    pinned = pinned
                )
            )
            return
        }
        val single = kind == Todo.KIND_TASK
        onConfirm(
            TodoDraft(
                id = initial?.id,
                title = title.trim(),
                note = note.trim(),
                dueAt = if (single) timeSelection.dueAt else 0L,
                startAt = if (single) timeSelection.startAt else 0L,
                endAt = if (single) timeSelection.endAt else 0L,
                allDay = single && timeSelection.allDay,
                priority = priority,
                reminderMinutes = if (single) timeSelection.reminderMinutes else -1,
                repeatRule = if (single) timeSelection.repeatRule else "none",
                tags = selectedTags,
                pinned = pinned,
                kind = kind,
                spanStartDay = if (kind == Todo.KIND_TASK) 0L else spanStart,
                spanEndDay = if (kind == Todo.KIND_LONGTERM) spanEnd else 0L,
                checkIns = initial?.checkInList ?: emptyList(),
                remindMinuteOfDay = if (kind == Todo.KIND_HABIT) habitRemind else -1,
                // 只有「单次事项 + 选了提醒时间」才谈得上系统闹钟，其余的归一到通知
                alarmStyle = if (single && timeSelection.reminderMinutes >= 0) {
                    alarmStyle
                } else {
                    Todo.ALARM_NOTIFICATION
                }
            )
        )
    }

    // 从右下角添加按钮处长出：锚点设在按钮位置，scale 0.06 → 1，临界阻尼收尾。
    // 减弱动态时只做短促淡入，不做缩放。
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // 先以 0 组合，再切到 1，动画才会真正播放（直接给 1 会跳过首帧动画）
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) tween(200) else spring(dampingRatio = 1f, stiffness = 320f),
        label = "sheet-enter"
    )
    val sheetScale = if (reduceMotion) 1f else 0.06f + 0.94f * enter

    // 两档 detent：初始半屏，上滑展开全屏；拖拽 1:1 跟手，松手按「位置 + 惯性投影」就近吸附。
    // 统一用一个高度比例作为唯一真值，吸附动画逐帧写回，可被下一次拖拽打断。
    var sheetFraction by remember { mutableFloatStateOf(SHEET_MEDIUM) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val contentScroll = rememberScrollState()

    // 跟手改高度：dy > 0 表示手指向下（面板变矮）
    fun dragBy(dyPx: Float) {
        sheetFraction = (sheetFraction - dyPx / screenHeightPx)
            .coerceIn(SHEET_MIN, SHEET_EXPANDED)
    }

    /**
     * 松手吸附。判定同时看「当前位置」和「0.2s 惯性投影」：
     * - 明确的上/下甩动先满足方向意图（上甩直接展开、下甩退一档）；
     * - 慢速拖动则按投影位置就近吸附到 全屏 / 半屏 / 关闭。
     */
    fun settle(from: Float, velocityY: Float) {
        settleJob?.cancel()
        val projected = from - velocityY * 0.20f / screenHeightPx
        val target: Float? = when {
            velocityY > 1100f -> if (from > 0.85f) SHEET_MEDIUM else null
            velocityY < -450f -> SHEET_EXPANDED
            projected >= 0.72f -> SHEET_EXPANDED
            projected >= 0.50f -> SHEET_MEDIUM
            else -> null
        }
        settleJob = scope.launch {
            val anim = Animatable(from)
            anim.animateTo(
                targetValue = target ?: 0f,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1f, stiffness = 380f)
            ) { sheetFraction = value }
            // 关闭时先让面板自己滑下去，再移除，避免直接消失
            if (target == null) onDismiss()
        }
    }

    // 内容区与面板共用一个纵向手势：内容滚到顶再继续下拉 → 面板跟着缩；
    // 面板未展开时上滑 → 先把面板展开（和 iOS sheet 一致，不需要去够顶部那条小横条）。
    val nestedScroll = remember(screenHeightPx) {
        object : NestedScrollConnection {
            var owned = false
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && contentScroll.value == 0) {
                    owned = true
                    dragBy(available.y)
                    return Offset(0f, available.y)
                }
                if (available.y < 0f && sheetFraction < SHEET_EXPANDED) {
                    owned = true
                    dragBy(available.y)
                    return Offset(0f, available.y)
                }
                if (available.y < 0f) owned = false
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!owned) return Velocity.Zero
                owned = false
                settle(sheetFraction, available.y)
                return available
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // 显式按系统安全区域裁切：状态栏/手势导航栏不会遮挡内容，
        // 同时用 imePadding 避免键盘弹出时盖住底部按钮。
        Box(modifier = Modifier.fillMaxSize()) {
            // 遮罩铺满全屏（含系统栏区域）：只画在安全区内的话，
            // 三键模式下底部会留下一条没有变暗的亮边
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * enter))
                    .clickable(interactionSource = null, indication = null) { onDismiss() }
            )

            // 面板本体只占安全区，三键条 / 手势条都不会盖住底部内容
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
            Box(
                modifier = Modifier
                    // 平板上把面板收在 620dp 内居中，避免输入区被拉到一屏宽
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(sheetFraction)
                    .graphicsLayer {
                        // 锚点对准右下角添加按钮的中心：面板从这里伸展出来
                        transformOrigin = TransformOrigin(0.92f, 0.94f)
                        scaleX = sheetScale
                        scaleY = sheetScale
                        alpha = enter
                    }
                    .background(colors.sheetBackground, RoundedCornerShape(topStart = radius + 10.dp, topEnd = radius + 10.dp))
                    .nestedScroll(nestedScroll)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                // 顶部抓取区：固定不滚动，跟手改变高度，松手吸附或关闭
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 24.dp)
                        .pointerInput(screenHeightPx) {
                            var tracker: VelocityTracker? = null
                            detectVerticalDragGestures(
                                onDragStart = {
                                    settleJob?.cancel()
                                    tracker = VelocityTracker()
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    tracker?.addPosition(change.uptimeMillis, change.position)
                                    dragBy(dragAmount)
                                },
                                onDragEnd = {
                                    val velocityY = tracker?.calculateVelocity()?.y ?: 0f
                                    tracker = null
                                    settle(sheetFraction, velocityY)
                                },
                                onDragCancel = {
                                    tracker = null
                                    settle(sheetFraction, 0f)
                                }
                            )
                        }
                ) {
                    // 拖拽指示条（capsule）
                    Box(
                        modifier = Modifier
                            .padding(top = 9.dp)
                            .size(width = 38.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.textTertiary.copy(alpha = 0.5f))
                            .align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = when {
                            sheetFraction >= SHEET_EXPANDED - 0.02f -> "下滑收起"
                            sheetFraction <= SHEET_MEDIUM + 0.02f -> "上滑展开、下滑关闭"
                            else -> "松手吸附到最近的档位"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(4.dp))
                }

                // 内容滚动区：确认按钮浮在它之上，自身不随滚动移动
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(contentScroll)
                        .padding(horizontal = 24.dp)
                ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = when {
                            mode == MODE_NOTE && initialNote == null -> "新建笔记"
                            mode == MODE_NOTE -> "编辑笔记"
                            initial == null -> "新建事项"
                            else -> "编辑事项"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    // 切换控件独占一行：右上角是常驻确认按钮，放同一行会被压住
                    ModeSwitch(mode = mode, onSelect = { mode = it })
                    Spacer(Modifier.height(10.dp))

                    TransparentInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = if (mode == MODE_NOTE) "标题（可留空）" else "要做什么?",
                        textStyle = TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    TransparentInput(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = if (mode == MODE_NOTE) "写点什么…" else "补充一点备注（可选）",
                        textStyle = TextStyle(fontSize = 14.sp, color = colors.textSecondary),
                        singleLine = mode != MODE_NOTE,
                        minLines = if (mode == MODE_NOTE) 6 else 1
                    )

                    if (mode == MODE_TODO) {
                    Spacer(Modifier.height(22.dp))
                    SectionLabel("事项分级")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        PRIORITIES.forEach { (value, label) ->
                            val selected = priority == value
                            val dot = when (value) {
                                0 -> colors.priorityHigh
                                1 -> colors.priorityMedium
                                else -> colors.priorityLow
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 3.dp)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accentSoft else Color.Transparent)
                                    .clickable { priority = value },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("任务类型")
                    KindSelector(selected = kind, onSelect = { switchKind(it) })

                    if (kind == Todo.KIND_TASK) {
                    Spacer(Modifier.height(20.dp))
                    SectionLabel("时间与提醒")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = if (timeSelection.primaryTime > 0L) {
                                formatShortDate(timeSelection.primaryTime)
                            } else "选择日期",
                            icon = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f),
                            onClick = { showTimeSheet = 0 }
                        )
                        Spacer(Modifier.width(8.dp))
                        PillButton(
                            text = if (timeSelection.primaryTime > 0L) {
                                if (timeSelection.allDay) "全天" else formatChineseTime(timeSelection.primaryTime)
                            } else "选择时间",
                            icon = Icons.Rounded.Schedule,
                            modifier = Modifier.weight(1f),
                            onClick = { showTimeSheet = 1 }
                        )
                    }
                    if (timeSelection.primaryTime > 0L) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = buildString {
                                if (timeSelection.startAt > 0L) {
                                    append("${formatShortDate(timeSelection.startAt)} ${formatChineseTime(timeSelection.startAt)} - ${formatChineseTime(timeSelection.endAt)}")
                                } else {
                                    append(formatChineseTime(timeSelection.dueAt))
                                }
                                if (timeSelection.reminderMinutes >= 0) {
                                    append(if (alarmStyle == Todo.ALARM_CLOCK) " · 系统闹钟" else " · 通知提醒")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }

                    if (timeSelection.primaryTime > 0L) {
                        Spacer(Modifier.height(18.dp))
                        SectionLabel("提醒方式")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReminderModeChip(
                                label = "通知",
                                icon = Icons.Rounded.Notifications,
                                selected = alarmStyle != Todo.ALARM_CLOCK,
                                enabled = timeSelection.reminderMinutes >= 0,
                                modifier = Modifier.weight(1f)
                            ) { alarmStyle = Todo.ALARM_NOTIFICATION }
                            ReminderModeChip(
                                label = "系统闹钟",
                                icon = Icons.Rounded.Alarm,
                                selected = alarmStyle == Todo.ALARM_CLOCK,
                                enabled = timeSelection.reminderMinutes >= 0,
                                modifier = Modifier.weight(1f)
                            ) { alarmStyle = Todo.ALARM_CLOCK }
                        }
                        Spacer(Modifier.height(8.dp))
                        val warning = alarmStyle == Todo.ALARM_CLOCK &&
                            !exactAlarmReady &&
                            timeSelection.reminderMinutes >= 0
                        Text(
                            text = when {
                                timeSelection.reminderMinutes < 0 ->
                                    "还没选提醒时间：在上面「时间」里设一个提醒，这条才会响"
                                warning ->
                                    "尚未获得「闹钟与提醒」权限，会先按普通通知响；到 设置 → 提醒与闹钟 里开启"
                                alarmStyle == Todo.ALARM_CLOCK ->
                                    "按闹钟音量响铃，锁屏时全屏亮起，点「完成」或「稍后」才停"
                                else ->
                                    "到点发一条通知，点开就能处理，不打断你正在做的事"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (warning) colors.danger else colors.textSecondary
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("重复")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        REPEATS.forEach { (key, label) ->
                            val selected = timeSelection.repeatRule == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accent else colors.miCardAlt)
                                    .clickable {
                                        timeSelection = timeSelection.copy(repeatRule = key)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) Color.White else colors.textSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    } else if (kind == Todo.KIND_LONGTERM) {
                        Spacer(Modifier.height(20.dp))
                        SectionLabel("任务周期")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            PillButton(
                                text = if (spanStart > 0L) formatShortDate(spanStart) else "开始日",
                                icon = Icons.Rounded.DateRange,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 0 }
                            )
                            Spacer(Modifier.width(8.dp))
                            PillButton(
                                text = if (spanEnd > 0L) formatShortDate(spanEnd) else "结束日",
                                icon = Icons.Rounded.EventAvailable,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 1 }
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        // 周期预览：区间 + 总天数 + 进度条，让「多久、走到哪了」一眼可见
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.accentSoft)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatSpanRange(spanStart, spanEnd).ifBlank { "选择开始日与结束日" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (spanStart > 0L && spanEnd >= spanStart) {
                                        "共 ${daysBetween(spanStart, spanEnd) + 1} 天"
                                    } else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                            if (spanStart > 0L && spanEnd >= spanStart) {
                                Spacer(Modifier.height(10.dp))
                                SpanProgressBar(progress = previewSpanProgress(spanStart, spanEnd))
                            }
                        }
                        if (spanError) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "结束日不能早于开始日",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.danger
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            "快捷周期",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SPAN_PRESETS.forEach { (label, offset) ->
                                val target = addDays(spanStart.coerceAtLeast(startOfDay(System.currentTimeMillis())), offset)
                                val selected = spanEnd == target
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.accent else colors.miCardAlt)
                                        .clickable {
                                            if (spanStart <= 0L) spanStart = startOfDay(System.currentTimeMillis())
                                            spanEnd = addDays(spanStart, offset)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) Color.White else colors.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(20.dp))
                        SectionLabel("打卡设置")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            PillButton(
                                text = if (spanStart > 0L) formatShortDate(spanStart) else "开始日",
                                icon = Icons.Rounded.DateRange,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 2 }
                            )
                            Spacer(Modifier.width(8.dp))
                            PillButton(
                                text = if (spanEnd > 0L) "至 ${formatShortDate(spanEnd)}" else "不设结束",
                                icon = Icons.Rounded.EventAvailable,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 3 }
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = buildString {
                                append("每天可打卡一次，点击卡片即打卡")
                                if (spanStart > 0L && spanEnd >= spanStart) {
                                    append(" · 共 ${daysBetween(spanStart, spanEnd) + 1} 天")
                                }
                                if (spanEnd > 0L && spanEnd < startOfDay(System.currentTimeMillis())) {
                                    append(" · 已过期")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )

                        if (initial != null && initial.isHabit) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.accentSoft)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.EventAvailable,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "已连续 ${initial.habitStreak} 天 · 累计 ${initial.habitTotal} 次" +
                                        if (initial.isCheckedInToday) " · 今日已打卡" else " · 今日未打卡",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.accent
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        // 每日提醒：一行状态 + 一排常用时间，点时间文本可精确到分钟
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.accentSoft)
                                .clickable { showHabitTime = true }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "每日提醒",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (habitRemind >= 0) formatMinuteOfDay(habitRemind) else "未设置",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (habitRemind >= 0) colors.accent else colors.textTertiary
                            )
                            if (habitRemind >= 0) {
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { habitRemind = -1 },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "关闭提醒",
                                        tint = colors.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            REMIND_PRESETS.forEach { (label, minute) ->
                                val active = habitRemind == minute
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) colors.accent else colors.miCardAlt)
                                        .clickable { habitRemind = minute },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (habitRemind >= 0) {
                                "每天 ${formatMinuteOfDay(habitRemind)} 提醒；当天打过卡后自动跳到第二天再提醒"
                            } else {
                                "设置提醒后，到点会推送一条通知，可以直接在通知上打卡"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }

                    } // 事项专属区块结束（分级 / 任务类型 / 时间与提醒）

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("标签")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (DEFAULT_TAGS + customTags).distinct().forEach { tag ->
                            SelectionChip(
                                text = tag,
                                selected = tag in selectedTags,
                                onClick = {
                                    selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCustomTag = true }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("自定义标签", style = MaterialTheme.typography.bodyMedium, color = colors.accent)
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pinned = !pinned },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("置顶显示", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                        NexioSwitch(checked = pinned, onCheckedChange = { pinned = it })
                    }
                    // 底部留白：让最后一项能完整滚到可见区顶端之上
                    Spacer(Modifier.height(28.dp))
                }
                }
                }

                // 确认按钮：固定在面板右上角，属于顶层浮层，不随内容滚动，
                // 也不会被手势导航条/键盘裁切。
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp, top = 8.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (canSubmit) colors.accent else colors.accentSoft)
                        .clickable(enabled = canSubmit) { submit() }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (canSubmit) Color.White else colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (initial == null) "创建" else "保存",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canSubmit) Color.White else colors.textTertiary
                    )
                }
            }
            }
        }
    }

    if (showHabitTime) {
        val base = Calendar.getInstance().apply {
            val m = if (habitRemind >= 0) habitRemind else 20 * 60
            set(Calendar.HOUR_OF_DAY, m / 60)
            set(Calendar.MINUTE, m % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        ClockPickerDialog(
            initial = base,
            onDismiss = { showHabitTime = false },
            onConfirm = { ms ->
                habitRemind = minuteOfDay(ms)
                showHabitTime = false
            }
        )
    }

    showTimeSheet?.let { tab ->
        TimePickerSheet(
            initial = timeSelection,
            initialTab = tab,
            onDismiss = { showTimeSheet = null },
            onConfirm = { result ->
                timeSelection = result
                showTimeSheet = null
            }
        )
    }

    dayPickerTarget?.let { target ->
        val (title, initialDay, allowClear, base, picks) = when (target) {
            0 -> DayPickerOptions(
                title = "开始日",
                initialDay = spanStart,
                allowClear = false,
                base = System.currentTimeMillis(),
                picks = listOf("今天" to 0, "明天" to 1, "下周一" to daysToNextMonday())
            )
            1 -> DayPickerOptions(
                title = "结束日",
                initialDay = spanEnd,
                allowClear = true,
                base = if (spanStart > 0L) spanStart else System.currentTimeMillis(),
                picks = emptyList()
            )
            2 -> DayPickerOptions(
                title = "打卡开始日",
                initialDay = spanStart,
                allowClear = true,
                base = System.currentTimeMillis(),
                picks = listOf("今天" to 0, "明天" to 1)
            )
            else -> DayPickerOptions(
                title = "打卡结束日",
                initialDay = spanEnd,
                allowClear = true,
                base = if (spanStart > 0L) spanStart else System.currentTimeMillis(),
                picks = listOf("1 个月" to 29, "3 个月" to 89, "1 年" to 364)
            )
        }
        DayPickerSheet(
            title = title,
            initialDay = initialDay,
            allowClear = allowClear,
            quickBase = base,
            quickPicks = picks,
            onDismiss = { dayPickerTarget = null },
            onConfirm = { day ->
                when (target) {
                    0 -> spanStart = if (day > 0L) day else spanStart
                    1 -> spanEnd = day
                    2 -> spanStart = day
                    else -> spanEnd = day
                }
                // 结束日早于开始日时顺手把范围拉正，避免用户被一个红字卡住
                if (spanStart > 0L && spanEnd > 0L && spanEnd < spanStart) {
                    if (target == 0 || target == 2) spanEnd = 0L else spanStart = spanEnd
                }
                dayPickerTarget = null
            }
        )
    }

    if (showCustomTag) {
        Dialog(onDismissRequest = { showCustomTag = false }) {
            Surface(
                shape = RoundedCornerShape(LocalCornerRadius.current + 6.dp),
                color = colors.sheetBackground
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("自定义标签", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = customTagInput,
                        onValueChange = { customTagInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.accentSoft, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(colors.accent),
                        singleLine = true
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showCustomTag = false }) {
                            Text("取消", color = colors.textSecondary)
                        }
                        Button(onClick = {
                            val tag = customTagInput.trim()
                            if (tag.isNotBlank()) {
                                onAddCustomTag(tag)
                                selectedTags = selectedTags + tag
                                customTagInput = ""
                                showCustomTag = false
                            }
                        }) { Text("添加") }
                    }
                }
            }
        }
    }
}

/**
 * 任务类型分段控件：一条轨道 + 三个等宽分段，选中项用强调色填充。
 * 用填充而不是下划线，因为这里切换的是「任务的结构」，不是同一份内容的分页。
 */
@Composable
private fun KindSelector(selected: String, onSelect: (String) -> Unit) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.miCardAlt)
            .padding(4.dp)
    ) {
        KINDS.forEach { (key, label, icon) ->
            val active = selected == key
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) colors.accent else Color.Transparent)
                    .clickable { onSelect(key) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (active) Color.White else colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (active) Color.White else colors.accent,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

/** 细进度条：长期任务走到哪一步 */
@Composable
private fun SpanProgressBar(progress: Float, height: androidx.compose.ui.unit.Dp = 5.dp) {
    val colors = LocalShuangxuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(colors.accent.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(height / 2))
                .background(colors.accent)
        )
    }
}

/** 当天第几分钟 → 20:00 */
internal fun formatMinuteOfDay(minute: Int): String =
    if (minute !in 0..1439) "" else "%02d:%02d".format(minute / 60, minute % 60)

/** 时间戳 → 当天第几分钟 */
internal fun minuteOfDay(ms: Long): Int {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

private fun addDays(day: Long, days: Int): Long = Calendar.getInstance().apply {
    timeInMillis = startOfDay(if (day > 0L) day else System.currentTimeMillis())
    add(Calendar.DAY_OF_MONTH, days)
}.timeInMillis

/** 距离下一个周一还有几天（今天就是周一时返回 7） */
private fun daysToNextMonday(): Int {
    val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    val diff = (Calendar.MONDAY - today + 7) % 7
    return if (diff == 0) 7 else diff
}

private data class DayPickerOptions(
    val title: String,
    val initialDay: Long,
    val allowClear: Boolean,
    val base: Long,
    val picks: List<Pair<String, Int>>
)

private fun daysBetween(start: Long, end: Long): Int =
    ((startOfDay(end) - startOfDay(start)) / 86_400_000L).toInt()

/** 预览用的进度：今天在区间里的位置，尚未开始为 0 */
private fun previewSpanProgress(start: Long, end: Long): Float {
    val total = daysBetween(start, end)
    if (total <= 0) return 1f
    val elapsed = daysBetween(start, startOfDay(System.currentTimeMillis()))
    return (elapsed.toFloat() / total).coerceIn(0f, 1f)
}

@Composable
private fun SectionLabel(text: String) {
    val colors = LocalShuangxuColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = colors.textPrimary,
        fontWeight = FontWeight.Medium
    )
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun TransparentInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    val colors = LocalShuangxuColors.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.accent),
        singleLine = singleLine,
        minLines = minLines,
        decorationBox = { inner ->
            // 占位符与输入叠在一起（而不是二选一）：空内容时也能看到光标、点哪都能唤起键盘
            Box {
                if (value.isEmpty()) {
                    Text(text = placeholder, style = textStyle.copy(color = colors.textTertiary))
                }
                inner()
            }
        }
    )
}

/** 「事项 / 笔记」形态切换：写待办还是写笔记，共用同一块面板 */
@Composable
private fun ModeSwitch(mode: String, onSelect: (String) -> Unit) {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.miCardAlt)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MODES.forEach { (value, label, icon) ->
            val selected = mode == value
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) colors.accent else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else colors.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else colors.textSecondary,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun PillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.miCardAlt)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, maxLines = 1)
    }
}

/**
 * 提醒方式选择：两个等宽胶囊。
 *
 * 没有做开关（Switch），是因为「通知 / 闹钟」是并列的两种做法，不是有/没有；
 * 用开关会让人以为关掉就不提醒了。选了提醒时间之后两项才可点，
 * 否则先给一句「还没选提醒时间」，比让人点开一个没反应的按钮更省事。
 */
@Composable
private fun ReminderModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    val contentColor = when {
        !enabled -> colors.textTertiary
        selected -> Color.White
        else -> colors.textSecondary
    }
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    selected && enabled -> colors.accent
                    enabled -> colors.miCardAlt
                    else -> colors.miCardAlt.copy(alpha = 0.5f)
                }
            )
            .clickable(enabled = enabled) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            fontWeight = if (selected && enabled) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun SelectionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val radius = LocalCornerRadius.current
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accent else colors.miCardAlt)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Color.White else colors.textPrimary
        )
    }
}
