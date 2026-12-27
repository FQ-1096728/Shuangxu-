package com.shuangxu.todo.ui.screens

import android.app.AlarmManager
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import com.shuangxu.todo.ui.nexioui.NexioOverlayDialog
import androidx.compose.ui.window.DialogProperties
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.NexioSwitch
import com.shuangxu.todo.ui.glass.liquidMorphFrame
import com.shuangxu.todo.ui.glass.liquidMorphPath
import com.shuangxu.todo.ui.glass.rememberDialogExitTransition
import com.shuangxu.todo.ui.glass.smoothStep
import com.shuangxu.todo.ui.nexioui.NexioButton
import com.shuangxu.todo.ui.nexioui.NexioChip
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.nexioui.NexioDialogCard
import com.shuangxu.todo.ui.nexioui.NexioIconButton
import com.shuangxu.todo.ui.nexioui.NexioProgressBar
import com.shuangxu.todo.ui.nexioui.NexioSegment
import com.shuangxu.todo.ui.nexioui.NexioSegmentedControl
import com.shuangxu.todo.ui.nexioui.NexioTextField
import com.shuangxu.todo.ui.nexioui.NexioTextButton
import com.shuangxu.todo.ui.nexioui.rememberNexioShape
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixLiquidCardMotion
import com.shuangxu.todo.ui.theme.MiuixSheetMotion
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.util.formatChineseTime
import com.shuangxu.todo.util.formatShortDate
import com.shuangxu.todo.util.formatSpanRange
import com.shuangxu.todo.util.startOfDay
import java.util.Calendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.NexioPalette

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
    Triple(MODE_TODO, "事项", NexioIcons.CheckCircle),
    Triple(MODE_NOTE, "笔记", NexioIcons.Notes)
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
    val alarmStyle: String = Todo.ALARM_NOTIFICATION,
    /** 长期任务的里程碑拆解（只保留标题非空的条目；其它类型为空） */
    val milestones: List<Milestone> = emptyList()
)

/** 任务类型选项：单次 / 长期 / 打卡 */
private val KINDS = listOf(
    Triple(Todo.KIND_TASK, "单次", NexioIcons.CheckCircle),
    Triple(Todo.KIND_LONGTERM, "长期", NexioIcons.DateRange),
    Triple(Todo.KIND_HABIT, "打卡", NexioIcons.EventAvailable)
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
    /**
     * 触发本次新建的加号按钮在窗口里的位置（`boundsInWindow`）：
     * 液化卡片以它的位置与尺寸为起点长成整张面板；外部入口（小组件 / 通知）未提供时从底部居中开始。
     */
    addOrigin: Rect? = null,
    /** 加号按钮是强调色实心圆（宽屏侧栏）：卡片起始底色按强调色交接，再淡回面板底色 */
    addOriginAccent: Boolean = false,
    /** 每次新建入口点击 / 外部新建请求递增：关闭途中再次收到时立刻反向展开，避免状态错乱 */
    openSignal: Int = 0,
    /**
     * 新建面板的液化进度（0..1）：与主页背景模糊共用同一条 Animatable，
     * 页面背景的模糊 / 清晰与卡片展开 / 收拢严格同源同步。
     */
    liquidProgress: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) },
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
    /** 长期任务的里程碑拆解：编辑时保留已有条目的 id / 完成状态，只改标题或增删 */
    var milestones by remember { mutableStateOf(initial?.milestoneList ?: emptyList()) }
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

    // ── 新建页「按钮液化」过渡 ─────────────────────────────────────────────────
    // 打开：新建按钮本身像一滴圆形液体撑开，整个放大过程保持正圆 / 胶囊形态（不出现方形四角），
    //      长满整张面板后才把圆角收成面板自身轮廓，内容在接近面板大小时渐显；
    // 返回：同一条进度沿临界阻尼弹簧反向松开圆角、缩回圆钮 —— 更慢、更柔、零回弹。
    // 单条 Animatable 是唯一进度源：随时可以被打断、反向或重来，不会叠加两套动画；
    // 它同时被主页背景模糊读取（见 HomeScreen 的 graphicsLayer），模糊与过渡天然同步。
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val scope = rememberCoroutineScope()

    var sheetFraction by remember { mutableFloatStateOf(SHEET_MEDIUM) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val contentScroll = rememberScrollState()

    var closing by remember { mutableStateOf(false) }
    var transitionJob by remember { mutableStateOf<Job?>(null) }
    var pendingSubmit by remember { mutableStateOf<(() -> Unit)?>(null) }
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    /** 起点画在圆钮中心的加号（替代逐渐淡出的真实按钮），绘制期随液化进度淡出 */
    val addGlyphPainter = rememberVectorPainter(NexioIcons.Add)

    fun playOpenLiquid() {
        // 已经完整打开且没有在关闭：重复的新建点击直接忽略，避免重启动画造成闪烁
        if (!closing && liquidProgress.value >= 0.999f) return
        closing = false
        // 关闭途中被重新打开：之前的待提交动作作废，避免「重开了却突然保存并关闭」
        pendingSubmit = null
        transitionJob?.cancel()
        if (reduceMotion) {
            scope.launch { liquidProgress.snapTo(1f) }
            return
        }
        transitionJob = scope.launch {
            liquidProgress.animateTo(
                targetValue = 1f,
                animationSpec = MiuixLiquidCardMotion.Expand
            )
        }
    }

    /**
     * 关闭（返回按钮 / 点遮罩 / 下滑 / 保存提交）统一入口：反向收缩回触发按钮播放完毕，
     * 才执行 [afterClose]（若有）并通知外层移除弹窗。
     * 重复调用幂等；关闭途中再次传入 afterClose 会挂到同一次收尾里，不会丢动作。
     */
    fun requestClose(afterClose: (() -> Unit)? = null) {
        if (afterClose != null) pendingSubmit = afterClose
        if (closing) return
        closing = true
        settleJob?.cancel()
        transitionJob?.cancel()
        if (reduceMotion) {
            scope.launch {
                liquidProgress.snapTo(0f)
                val action = pendingSubmit
                pendingSubmit = null
                action?.invoke()
                latestOnDismiss()
            }
            return
        }
        transitionJob = scope.launch {
            // 返回：临界阻尼弹簧慢收（无过冲、无振荡尾巴），背景模糊随进度先一步淡尽
            liquidProgress.animateTo(
                targetValue = 0f,
                animationSpec = MiuixLiquidCardMotion.Collapse
            )
            // 收拢到位：进度归零（此时卡片早已淡尽、背景也已清晰，这一步不可见），再执行提交 / 卸载
            liquidProgress.snapTo(0f)
            val action = pendingSubmit
            pendingSubmit = null
            action?.invoke()
            latestOnDismiss()
        }
    }

    // 首次进入，以及关闭途中再次收到新建请求（快速连点 / 外部入口重入）都走同一条打开逻辑
    LaunchedEffect(openSignal) { playOpenLiquid() }

    // 两档 detent：初始半屏，上滑展开全屏；拖拽 1:1 跟手，松手按「位置 + 惯性投影」就近吸附。
    // 统一用一个高度比例作为唯一真值，吸附动画逐帧写回，可被下一次拖拽打断。
    // 跟手改高度：dy > 0 表示手指向下（面板变矮）
    fun dragBy(dyPx: Float) {
        if (closing) return
        sheetFraction = (sheetFraction - dyPx / screenHeightPx)
            .coerceIn(SHEET_MIN, SHEET_EXPANDED)
    }

    /**
     * 松手吸附。判定同时看「当前位置」和「0.2s 惯性投影」：
     * - 明确的上/下甩动先满足方向意图（上甩直接展开、下甩退一档）；
     * - 慢速拖动则按投影位置就近吸附到 全屏 / 半屏 / 关闭。
     */
    fun settle(from: Float, velocityY: Float) {
        if (closing) return
        settleJob?.cancel()
        val projected = from - velocityY * 0.20f / screenHeightPx
        val target: Float? = when {
            velocityY > 1100f -> if (from > 0.85f) SHEET_MEDIUM else null
            velocityY < -450f -> SHEET_EXPANDED
            projected >= 0.72f -> SHEET_EXPANDED
            projected >= 0.50f -> SHEET_MEDIUM
            else -> null
        }
        if (target == null) {
            // 下滑返回：不再先把面板降到 0 再播收缩（那样第二段落在 0 高度上不可见、还多等一截），
            // 直接从松手时的实际高度/位置沿反向液化连续缩回触发按钮，走同一条 requestClose 收尾。
            requestClose()
            return
        }
        settleJob = scope.launch {
            val anim = Animatable(from)
            anim.animateTo(
                targetValue = target,
                animationSpec = if (reduceMotion) snap() else MiuixSheetMotion.settle()
            ) { sheetFraction = value }
        }
    }

    // 提交动作：右上角确认按钮与（误触时的）键盘完成都走这里。
    // 提交成功也走同一套反向液化：先让页面收缩回按钮，落位后再保存并关闭；
    // 期间重复点击会被 closing 挡住，不会出现「已保存但动画还在跑」的错乱。
    fun submit() {
        if (!canSubmit || closing) return
        val action: () -> Unit = if (mode == MODE_NOTE) {
            {
                onConfirmNote(
                    NoteDraft(
                        id = initialNote?.id,
                        title = title.trim(),
                        content = note.trim(),
                        tags = selectedTags,
                        pinned = pinned
                    )
                )
            }
        } else {
            val single = kind == Todo.KIND_TASK
            {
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
                        // 单次事项选了提醒时间的都统一走「系统闹钟联动」；其他类型不参与事项提醒调度
                        alarmStyle = if (single && timeSelection.reminderMinutes >= 0) {
                            Todo.ALARM_CLOCK
                        } else {
                            Todo.ALARM_NOTIFICATION
                        },
                        milestones = if (kind == Todo.KIND_LONGTERM) {
                            milestones
                                .map { it.copy(title = it.title.trim()) }
                                .filter { it.title.isNotEmpty() }
                        } else {
                            emptyList()
                        }
                    )
                )
            }
        }
        requestClose(afterClose = action)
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

    // 面板最终落位矩形（窗口坐标）：液化轮廓根据它和触发按钮的位置反推每一帧形状
    var panelRect by remember { mutableStateOf(Rect.Zero) }

    NexioOverlayDialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // 显式按系统安全区域裁切：状态栏/手势导航栏不会遮挡内容，
        // 同时用 imePadding 避免键盘弹出时盖住底部按钮。
        Box(modifier = Modifier.fillMaxSize()) {
            // 遮罩铺满全屏（含系统栏区域），随卡片展开渐暗：展开途中仍能看到背后的页面上下文；
            // 只画在安全区内的话，三键模式下底部会留下一条没有变暗的亮边
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val dim = if (colors.isDark) 0.6f else 0.3f
                        // 遮罩与液化同步：方块开始拉开成面板时渐暗，缩回方块时先一步淡尽
                        drawRect(
                            Color.Black.copy(
                                alpha = dim * smoothStep(
                                    MiuixLiquidCardMotion.DimStart,
                                    MiuixLiquidCardMotion.DimEnd,
                                    liquidProgress.value
                                )
                            )
                        )
                    }
                    .clickable(interactionSource = null, indication = null) { requestClose() }
            )

            // 面板本体只占安全区，三键条 / 手势条都不会盖住底部内容
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
            // 外层只负责量出面板最终落位（宽度上限 620dp），两档高度由 sheetFraction 控制
            Box(
                modifier = Modifier
                    // 平板上把面板收在 620dp 内居中，避免输入区被拉到一屏宽
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(sheetFraction)
                    .onGloballyPositioned { panelRect = it.boundsInWindow() }
            ) {
            // 液化轮廓：在绘制阶段按弹簧进度求出「圆形按钮 → 圆角胶囊 → 整张面板」每一帧的轮廓。
            // 不缩放内容图层：轮廓在面板局部坐标系里直接画，圆角与四边鼓胀都按真实像素计算；
            // 长大阶段圆角恒为短边一半（正圆 / 胶囊），长满面板后才收成面板圆角，中途不会出现四角。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val p = liquidProgress.value
                        val panelWindow = panelRect
                        if (panelWindow.width <= 0f || panelWindow.height <= 0f || size.width <= 0f) return@drawWithContent

                        // 起点：触发按钮矩形；外部入口没有按钮坐标时退回面板底部居中的 56dp 虚拟按钮
                        val anchorWindow = addOrigin?.takeIf { it.width > 0f && it.height > 0f }
                            ?: Rect(
                                panelWindow.left + panelWindow.width / 2f - 28.dp.toPx(),
                                panelWindow.bottom - 56.dp.toPx(),
                                panelWindow.left + panelWindow.width / 2f + 28.dp.toPx(),
                                panelWindow.bottom
                            )
                        // 绘制节点局部坐标 = 窗口坐标 - 面板最终左上角（面板尺寸即本节点尺寸）
                        val anchor = Rect(
                            anchorWindow.left - panelWindow.left,
                            anchorWindow.top - panelWindow.top,
                            anchorWindow.right - panelWindow.left,
                            anchorWindow.bottom - panelWindow.top
                        )
                        val panel = Rect(0f, 0f, size.width, size.height)
                        val frame = liquidMorphFrame(
                            anchor = anchor,
                            panel = panel,
                            panelTopCorner = (radius + 10.dp).toPx(),
                            progress = p
                        )
                        val path = liquidMorphPath(frame)

                        // 底色：宽屏侧栏的强调色圆钮从强调色交接，液化展开途中淡回面板底色
                        val surface = if (addOriginAccent) {
                            androidx.compose.ui.graphics.lerp(
                                colors.accent,
                                colors.sheetBackground,
                                smoothStep(
                                    MiuixLiquidCardMotion.SurfaceFadeStart,
                                    MiuixLiquidCardMotion.SurfaceFadeEnd,
                                    p
                                )
                            )
                        } else {
                            colors.sheetBackground
                        }
                        drawPath(path, surface)

                        // 圆钮上的加号：起点与真实按钮重合，随液化膨大淡出，之后由面板内容接管
                        val glyphAlpha = 1f - smoothStep(
                            MiuixLiquidCardMotion.GlyphFadeStart,
                            MiuixLiquidCardMotion.GlyphFadeEnd,
                            p
                        )
                        if (glyphAlpha > 0.004f) {
                            val glyphSide = 24.dp.toPx() * (
                                1f + 0.12f * smoothStep(0f, MiuixLiquidCardMotion.GrowEnd, p)
                                )
                            val glyphTopLeft = Offset(
                                frame.rect.center.x - glyphSide / 2f,
                                frame.rect.center.y - glyphSide / 2f
                            )
                            translate(left = glyphTopLeft.x, top = glyphTopLeft.y) {
                                with(addGlyphPainter) {
                                    draw(
                                        size = Size(glyphSide, glyphSide),
                                        alpha = glyphAlpha,
                                        colorFilter = ColorFilter.tint(
                                            if (addOriginAccent) Color.White else colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }

                        clipPath(path) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .nestedScroll(nestedScroll)
            ) {
                // 内容层：卡片长大途中渐显，并做一次轻微等比落位（不随卡片拉伸文字）
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = liquidProgress.value
                            alpha = smoothStep(
                                MiuixLiquidCardMotion.ContentFadeStart,
                                MiuixLiquidCardMotion.ContentFadeEnd,
                                p
                            )
                            val s = MiuixLiquidCardMotion.ContentStartScale +
                                (1f - MiuixLiquidCardMotion.ContentStartScale) * smoothStep(0f, 0.92f, p)
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0.5f, 0.45f)
                        }
                ) {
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
                            .clip(NexioCornerShape(2.dp))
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
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    // 切换控件独占一行：右上角是常驻确认按钮，放同一行会被压住
                    ModeSwitch(mode = mode, onSelect = { mode = it })
                    Spacer(Modifier.height(10.dp))

                    NexioTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = if (mode == MODE_NOTE) "标题（可留空）" else "要做什么?",
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(
                            fontSize = NexioTheme.textStyles.sectionTitle.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        ),
                        cornerRadius = 20.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    NexioTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = if (mode == MODE_NOTE) "写点什么…" else "补充一点备注（可选）",
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = NexioTheme.textStyles.body2.fontSize, color = colors.textPrimary),
                        singleLine = mode != MODE_NOTE,
                        minLines = if (mode == MODE_NOTE) 6 else 1,
                        cornerRadius = 20.dp
                    )

                    AnimatedVisibility(
                        visible = mode == MODE_TODO,
                        enter = miuixMorphEnter(reduceMotion),
                        exit = miuixMorphExit(reduceMotion)
                    ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(22.dp))
                    SectionLabel("事项分级")
                    NexioSegmentedControl(
                        options = PRIORITIES.map { (value, label) ->
                            NexioSegment(
                                label = label,
                                dotColor = when (value) {
                                    0 -> colors.priorityHigh
                                    1 -> colors.priorityMedium
                                    else -> colors.priorityLow
                                }
                            )
                        },
                        selectedIndex = PRIORITIES.indexOfFirst { it.first == priority }.coerceAtLeast(0),
                        onSelect = { priority = PRIORITIES[it].first },
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp,
                        cornerRadius = 15.dp
                    )

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("任务类型")
                    KindSelector(selected = kind, onSelect = { switchKind(it) })

                    AnimatedVisibility(
                        visible = kind == Todo.KIND_TASK,
                        enter = miuixMorphEnter(reduceMotion),
                        exit = miuixMorphExit(reduceMotion)
                    ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(20.dp))
                    SectionLabel("时间与提醒")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = if (timeSelection.primaryTime > 0L) {
                                formatShortDate(timeSelection.primaryTime)
                            } else "选择日期",
                            icon = NexioIcons.CalendarMonth,
                            modifier = Modifier.weight(1f),
                            onClick = { showTimeSheet = 0 }
                        )
                        Spacer(Modifier.width(8.dp))
                        PillButton(
                            text = if (timeSelection.primaryTime > 0L) {
                                if (timeSelection.allDay) "全天" else formatChineseTime(timeSelection.primaryTime)
                            } else "选择时间",
                            icon = NexioIcons.Schedule,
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
                                    append(" · 系统闹钟联动")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }

                    if (timeSelection.primaryTime > 0L) {
                        Spacer(Modifier.height(18.dp))
                        SectionLabel("提醒 · 系统闹钟联动")
                        val warning = !exactAlarmReady && timeSelection.reminderMinutes >= 0
                        Text(
                            text = when {
                                timeSelection.reminderMinutes < 0 ->
                                    "还没选提醒时间：在上面「时间」里选一个提醒（不提醒 = 关闭），这条才会响"
                                warning ->
                                    "尚未获得「闹钟与提醒」权限，到点可能略有延迟；到 设置 → 提醒与权限 里开启"
                                else ->
                                    "到点会联动手机系统闹钟：按闹钟音量响铃并在通知栏提醒，点「完成」或「稍后 10 分钟」才停；修改时间会自动更新，完成或删除会自动取消"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (warning) colors.danger else colors.textSecondary
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("重复")
                    NexioSegmentedControl(
                        options = REPEATS.map { NexioSegment(it.second) },
                        selectedIndex = REPEATS.indexOfFirst { it.first == timeSelection.repeatRule },
                        onSelect = { timeSelection = timeSelection.copy(repeatRule = REPEATS[it].first) },
                        modifier = Modifier.fillMaxWidth(),
                        height = 42.dp,
                        cornerRadius = 14.dp,
                        textStyle = MaterialTheme.typography.labelMedium
                    )
                    }
                    }
                    AnimatedVisibility(
                        visible = kind == Todo.KIND_LONGTERM,
                        enter = miuixMorphEnter(reduceMotion),
                        exit = miuixMorphExit(reduceMotion)
                    ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(20.dp))
                        SectionLabel("任务周期")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            PillButton(
                                text = if (spanStart > 0L) formatShortDate(spanStart) else "开始日",
                                icon = NexioIcons.DateRange,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 0 }
                            )
                            Spacer(Modifier.width(8.dp))
                            PillButton(
                                text = if (spanEnd > 0L) formatShortDate(spanEnd) else "结束日",
                                icon = NexioIcons.EventAvailable,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 1 }
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        // 周期预览：区间 + 总天数 + 进度条，让「多久、走到哪了」一眼可见
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(NexioCornerShape(16.dp))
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
                        NexioSegmentedControl(
                            options = SPAN_PRESETS.map { NexioSegment(it.first) },
                            selectedIndex = SPAN_PRESETS.indexOfFirst { (_, offset) ->
                                spanEnd == addDays(
                                    spanStart.coerceAtLeast(startOfDay(System.currentTimeMillis())),
                                    offset
                                )
                            },
                            onSelect = { index ->
                                val offset = SPAN_PRESETS[index].second
                                if (spanStart <= 0L) spanStart = startOfDay(System.currentTimeMillis())
                                spanEnd = addDays(spanStart, offset)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 40.dp,
                            cornerRadius = 13.dp
                        )

                        Spacer(Modifier.height(18.dp))
                        SectionLabel("里程碑拆解（可选）")
                        Text(
                            text = "把长期目标拆成几步，之后在卡片上可以逐项勾选完成；全部勾完，任务就完成了。",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        milestones.forEachIndexed { index, milestone ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 序号圆点：明确这是第几步
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(NexioCapsuleShape)
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (index + 1).toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                NexioTextField(
                                    value = milestone.title,
                                    onValueChange = { input ->
                                        milestones = milestones.map {
                                            if (it.id == milestone.id) it.copy(title = input) else it
                                        }
                                    },
                                    placeholder = "第 ${index + 1} 步要达成什么",
                                    modifier = Modifier.weight(1f),
                                    textStyle = TextStyle(
                                        fontSize = NexioTheme.textStyles.field.fontSize,
                                        color = colors.textPrimary
                                    ),
                                    cornerRadius = 16.dp
                                )
                                Spacer(Modifier.width(4.dp))
                                NexioIconButton(
                                    icon = NexioIcons.Close,
                                    contentDescription = "删除第 ${index + 1} 个里程碑",
                                    onClick = { milestones = milestones.filterNot { it.id == milestone.id } },
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    contentColor = colors.textTertiary
                                )
                            }
                        }
                        NexioButton(
                            text = if (milestones.isEmpty()) "添加里程碑" else "再加一步",
                            icon = NexioIcons.Add,
                            onClick = { milestones = milestones + Milestone() },
                            primary = false,
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp,
                            cornerRadius = 14.dp
                        )
                    }
                    }
                    AnimatedVisibility(
                        visible = kind == Todo.KIND_HABIT,
                        enter = miuixMorphEnter(reduceMotion),
                        exit = miuixMorphExit(reduceMotion)
                    ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(20.dp))
                        SectionLabel("打卡设置")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            PillButton(
                                text = if (spanStart > 0L) formatShortDate(spanStart) else "开始日",
                                icon = NexioIcons.DateRange,
                                modifier = Modifier.weight(1f),
                                onClick = { dayPickerTarget = 2 }
                            )
                            Spacer(Modifier.width(8.dp))
                            PillButton(
                                text = if (spanEnd > 0L) "至 ${formatShortDate(spanEnd)}" else "不设结束",
                                icon = NexioIcons.EventAvailable,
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
                                    .clip(NexioCornerShape(16.dp))
                                    .background(colors.accentSoft)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    NexioIcons.EventAvailable,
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
                        val remindInteraction = remember { MutableInteractionSource() }
                        val remindScale = rememberNexioPressScale(remindInteraction, 0.97f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .graphicsLayer {
                                    scaleX = remindScale
                                    scaleY = remindScale
                                }
                                .clip(rememberNexioShape(16.dp))
                                .background(colors.accentSoft)
                                .clickable(
                                    interactionSource = remindInteraction,
                                    indication = LocalIndication.current
                                ) { showHabitTime = true }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                NexioIcons.Alarm,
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
                                        .clip(NexioCapsuleShape)
                                        .clickable { habitRemind = -1 },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        NexioIcons.Close,
                                        contentDescription = "关闭提醒",
                                        tint = colors.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        NexioSegmentedControl(
                            options = REMIND_PRESETS.map { NexioSegment(it.first) },
                            selectedIndex = REMIND_PRESETS.indexOfFirst { it.second == habitRemind },
                            onSelect = { habitRemind = REMIND_PRESETS[it].second },
                            modifier = Modifier.fillMaxWidth(),
                            height = 38.dp,
                            cornerRadius = 13.dp,
                            textStyle = MaterialTheme.typography.labelMedium
                        )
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
                    }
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
                        NexioChip(
                            text = "自定义标签",
                            selected = false,
                            onClick = { showCustomTag = true },
                            leadingIcon = NexioIcons.Add,
                            height = 40.dp,
                            cornerRadius = 12.dp,
                            unselectedContentColor = colors.accent
                        )
                    }

                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pinned = !pinned },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(NexioIcons.PushPin, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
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
                NexioButton(
                    text = if (initial == null) "创建" else "保存",
                    icon = NexioIcons.Check,
                    onClick = { submit() },
                    enabled = canSubmit,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp, top = 8.dp),
                    cornerRadius = 19.dp,
                    height = 38.dp,
                    contentHorizontalPadding = 14.dp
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
        val exit = rememberDialogExitTransition(reduceMotion)
        fun closeTagDialog(after: () -> Unit = { showCustomTag = false }) = exit.dismissThen(after)
        NexioOverlayDialog(onDismissRequest = { closeTagDialog() }) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val t = exit.progress.value.coerceIn(0f, 1f)
                    alpha = t
                    val s = 0.94f + 0.06f * t
                    scaleX = s
                    scaleY = s
                }
            ) {
            NexioDialogCard(modifier = Modifier.fillMaxWidth()) {
                Text("自定义标签", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(14.dp))
                NexioTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    placeholder = "输入标签名",
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = NexioTheme.textStyles.field.fontSize),
                    cornerRadius = 16.dp
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    NexioTextButton(
                        text = "取消",
                        onClick = { closeTagDialog() },
                        color = colors.textSecondary
                    )
                    NexioButton(
                        text = "添加",
                        onClick = {
                            val tag = customTagInput.trim()
                            if (tag.isNotBlank()) {
                                closeTagDialog {
                                    onAddCustomTag(tag)
                                    selectedTags = selectedTags + tag
                                    customTagInput = ""
                                    showCustomTag = false
                                }
                            }
                        },
                        height = 40.dp,
                        cornerRadius = 14.dp
                    )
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
    NexioSegmentedControl(
        options = KINDS.map { NexioSegment(label = it.second, icon = it.third) },
        selectedIndex = KINDS.indexOfFirst { it.first == selected },
        onSelect = { onSelect(KINDS[it].first) },
        modifier = Modifier.fillMaxWidth(),
        height = 44.dp,
        cornerRadius = 15.dp
    )
}

/** 细进度条：长期任务走到哪一步 */
@Composable
private fun SpanProgressBar(progress: Float, height: androidx.compose.ui.unit.Dp = 5.dp) {
    val colors = LocalShuangxuColors.current
    NexioProgressBar(
        progress = progress,
        modifier = Modifier.fillMaxWidth(),
        height = height.coerceAtLeast(6.dp),
        color = colors.accent,
        trackColor = colors.accent.copy(alpha = 0.18f)
    )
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
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = NexioPalette.Muted,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 4.dp)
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
    NexioSegmentedControl(
        options = MODES.map { NexioSegment(label = it.second, icon = it.third) },
        selectedIndex = MODES.indexOfFirst { it.first == mode },
        onSelect = { onSelect(MODES[it].first) },
        modifier = Modifier.width(156.dp),
        height = 36.dp,
        cornerRadius = 18.dp,
        textStyle = MaterialTheme.typography.labelLarge
    )
}

@Composable
private fun PillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NexioButton(
        text = text,
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        primary = false,
        height = 48.dp,
        cornerRadius = 16.dp,
        contentHorizontalPadding = 12.dp
    )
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
            .clip(NexioCornerShape(14.dp))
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
    NexioChip(
        text = text,
        selected = selected,
        onClick = onClick,
        height = 40.dp,
        cornerRadius = 12.dp
    )
}
