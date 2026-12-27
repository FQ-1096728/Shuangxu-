package com.shuangxu.todo.ui.screens

import com.shuangxu.todo.ui.nexioui.NexioBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import com.shuangxu.todo.ui.nexioui.NexioPopupMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.data.Pages
import com.shuangxu.todo.viewmodel.UpdateViewModel
import com.shuangxu.todo.data.Todo
import com.haooz.softglass.backdrop.GlassBackdrop
import com.shuangxu.todo.ui.components.AppleGlassSurface
import com.shuangxu.todo.ui.components.DraggableNavBar
import com.shuangxu.todo.ui.components.SoftGlassTopChrome
import com.shuangxu.todo.ui.components.TodoActionMenu
import com.shuangxu.todo.ui.components.UpdatePromptDialog
import com.shuangxu.todo.ui.components.WideNavRail
import com.shuangxu.todo.ui.glass.glassBackdropSource
import com.shuangxu.todo.ui.glass.liquidCardBackdropBlur
import com.shuangxu.todo.ui.glass.rememberGlassBackdrop
import com.shuangxu.todo.ui.glass.smoothStep
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.MiuixMotion
import com.shuangxu.todo.ui.theme.MiuixNavMotion
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import com.shuangxu.todo.ui.theme.ShuangxuColors
import com.shuangxu.todo.ui.theme.miuixMorphEnter
import com.shuangxu.todo.ui.theme.miuixMorphExit
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.LocalFloatingNavBar
import com.shuangxu.todo.ui.util.rememberListBottomInset
import com.shuangxu.todo.util.formatFullDate
import com.shuangxu.todo.util.startOfDay
import com.shuangxu.todo.viewmodel.MainViewModel
import com.shuangxu.todo.viewmodel.TutorialViewModel
import java.util.Calendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape

/**
 * 今日页排序 / 分组方式。
 *
 * 0 智能：置顶 → 有时间在前 → 时间先后 → 优先级。日常最顺手，大多数时候不用改。
 * 2 按优先级分组：置顶与高 / 中 / 低逐段分开，各带小标题，区里仍按时间走。
 * 3 按任务类型分组：单次 / 长期 / 打卡逐段分开，各带小标题，区里仍按时间走。
 *
 * 数值沿用历史编码：旧值 1「优先级优先」已下线，读取时在 AppPrefs.todaySort 里归一化为 0。
 */
private const val SORT_SMART = 0
private const val SORT_PRIORITY_GROUP = 2
private const val SORT_KIND_GROUP = 3

/** 顶栏玻璃延伸带统一高度：今日排序胶囊 / 全部筛选带 / 日历月份导航都住在这 38dp 里 */
internal val HomeHeaderBandHeight: Dp = 38.dp

/** 三档排序 / 分组的文案：值 / 名称 / 一句话说明 */
private val SORT_MODES = listOf(
    Triple(SORT_SMART, "智能排序", "按时间先后，到点要紧的靠前"),
    Triple(SORT_PRIORITY_GROUP, "按优先级分组", "分出置顶与高 / 中 / 低，各带小标题"),
    Triple(SORT_KIND_GROUP, "按任务类型分组", "单次 / 长期 / 打卡，各带小标题")
)

/** 智能排序：置顶 → 有时间在前 → 时间先后 → 优先级 → 创建时间 */
private fun sortTodos(list: List<Todo>): List<Todo> =
    list.sortedWith(
        compareByDescending<Todo> { it.pinned }
            .thenBy { it.primaryTime == 0L }
            .thenBy { it.primaryTime }
            .thenBy { it.priority }
            .thenByDescending { it.createdAt }
    )

private fun priorityLabel(priority: Int): String = when (priority) {
    0 -> "高优先级"
    1 -> "中优先级"
    2 -> "低优先级"
    else -> "其他"
}

private fun priorityAccent(priority: Int, colors: ShuangxuColors): Color = when (priority) {
    0 -> colors.priorityHigh
    1 -> colors.priorityMedium
    2 -> colors.priorityLow
    else -> colors.textTertiary
}

/**
 * 把已排好序的今日列表切成「置顶 / 高 / 中 / 低」几段（按优先级分组用）。
 *
 * 置顶单独成段而不是混进优先级里：置顶是用户手动指定的「先看这个」，
 * 优先级是事情的轻重，两者语义不同，混在一起会让置顶在分组里丢掉存在感。
 * 段内顺序沿用传进来的列表（已按时间排过）。
 */
private fun buildSections(list: List<Todo>, colors: ShuangxuColors): List<TodoSection> {
    val pinned = list.filter { it.pinned }
    val rest = list.filter { !it.pinned }
    val sections = mutableListOf<TodoSection>()
    if (pinned.isNotEmpty()) {
        sections += TodoSection("置顶", colors.accent, pinned)
    }
    rest.groupBy { it.priority }.toSortedMap().forEach { (priority, items) ->
        if (items.isNotEmpty()) {
            sections += TodoSection(priorityLabel(priority), priorityAccent(priority, colors), items)
        }
    }
    return sections
}

/**
 * 把已排好序的今日列表切成「单次 / 长期 / 打卡」几段（按任务类型分组用）。
 * 空段跳过；置顶项在各自类型段内仍排最前（沿用传入顺序）。
 */
private fun buildKindSections(list: List<Todo>, colors: ShuangxuColors): List<TodoSection> {
    val kinds = listOf(
        Triple(Todo.KIND_TASK, "单次", colors.accent),
        Triple(Todo.KIND_LONGTERM, "长期", colors.warning),
        Triple(Todo.KIND_HABIT, "打卡", colors.success)
    )
    return kinds.mapNotNull { (kind, title, accent) ->
        val items = list.filter { it.taskKind == kind }
        if (items.isEmpty()) null else TodoSection(title, accent, items)
    }
}

/**
 * 宽屏下给单列内容限宽并居中。
 *
 * 平板上把列表拉满一整行，卡片会长得像横幅；收在 760dp 左右更接近阅读宽度。
 * 窄屏直接透传，不做任何包装。
 */
@Composable
private fun CenteredContent(wide: Boolean, content: @Composable () -> Unit) {
    if (!wide) {
        content()
        return
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxHeight()) { content() }
    }
}

@Composable
fun HomeScreen(vm: MainViewModel, addRequests: Int = 0) {
    val colors = LocalShuangxuColors.current
    val todos by vm.todos.collectAsState()
    val notes by vm.notes.collectAsState()
    val prefs by vm.prefs.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedPage by remember { mutableStateOf(prefs.navOrder.firstOrNull() ?: Pages.TODAY) }
    var showSettings by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    /**
     * 新建面板的液化进度（0..1），面板与主页背景模糊共用这一条 Animatable：
     * 只有绘制阶段（graphicsLayer / drawWithContent）读取，不会引起逐帧重组。
     */
    val addLiquidProgress = remember { Animatable(0f) }
    /** 当前可见的新建按钮在窗口里的位置：液化卡片从它长成新建面板 */
    var addButtonBounds by remember { mutableStateOf<Rect?>(null) }
    /** 当前新建按钮是否是宽屏侧栏的强调色实心圆（决定卡片起始底色是否按强调色交接） */
    var addButtonAccent by remember { mutableStateOf(false) }
    /** 每次「新建」入口点击 / 外部请求 +1，供新建页在关闭途中被打断后立刻反向扩散 */
    var addSessionToken by remember { mutableIntStateOf(0) }
    /**
     * 新建按钮自身的不透明度：弹层里的液化轮廓从按钮同位置、同形状的圆形起步并接棒后，
     * 原按钮在进度最初几个百分点内淡出（关闭收回到圆钮时再淡回），
     * 这样看起来就是按钮本身液化展开，而不是按钮留在原地、另有一张卡片飞出来。
     * 只在 graphicsLayer 绘制阶段读取，不引起逐帧重组。
     */
    val addButtonAlpha: () -> Float = remember(addLiquidProgress) {
        { 1f - smoothStep(0f, 0.06f, addLiquidProgress.value) }
    }
    var menuTodo by remember { mutableStateOf<Todo?>(null) }
    var editingTodo by remember { mutableStateOf<Todo?>(null) }
    /** 正在编辑的笔记；为 null 且 showAdd 为真时表示新建 */
    var editingNote by remember { mutableStateOf<Note?>(null) }
    /** 明明是从「霜记」页点加号进来的，面板就该直接落在笔记形态 */
    var startInNoteMode by remember { mutableStateOf(false) }
    /** 主页在「霜序」（待办）与「霜记」（笔记）之间切换 */
    var notesMode by remember { mutableStateOf(false) }
    /** 首次进入不做场景淡入；之后在霜序 / 霜记之间切换时才播放 */
    var sceneAnimate by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { sceneAnimate = true }
    /** 「关于软件」是设置页下面的独立一级页面 */
    var showAbout by remember { mutableStateOf(false) }

    /** 「全部」页标签筛选与分组视图状态：顶栏筛选带与列表共用，切页回来不丢 */
    var allFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var allGrouped by rememberSaveable { mutableStateOf(false) }

    /** 日历页月份 / 选中日 / 收起状态：顶栏月份导航与日历内容共用 */
    var calMonthOffset by rememberSaveable { mutableIntStateOf(0) }
    var calSelectedDay by rememberSaveable {
        mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH))
    }
    var calCollapsed by rememberSaveable { mutableStateOf(false) }

    // 更新流程独立成一个 VM：启动时自动查一次清单（只查不下载）
    val updateVm: UpdateViewModel = viewModel()
    val updateState by updateVm.state.collectAsStateWithLifecycle()

    // 功能导览：有新内容才出现（老用户升级只补看新增的几条）
    val tutorialVm: TutorialViewModel = viewModel()
    val tutorialSteps by tutorialVm.steps.collectAsState()
    val tutorialVisible by tutorialVm.visible.collectAsState()

    // 弹窗出现时把下层页面糊掉，形成「模糊背景 + 高亮卡片」；
    // 导览是全屏的不透明页，它在的时候不需要弹窗，也不需要模糊。
    val promptOn = updateState.showPrompt && !tutorialVisible

    // 详情页的「修改」与长按菜单的「编辑」共用同一个入口
    fun openEditor(todo: Todo) {
        editingTodo = todo
        showAdd = true
    }

    /** 面板关闭时把三种「带着什么内容进来」的状态一起清掉，否则下次会串味 */
    fun closeAddPanel() {
        showAdd = false
        editingTodo = null
        editingNote = null
        startInNoteMode = false
    }

    // ---------------------------------------------------------------- 设置页转场
    // reveal 是「设置页露出比例」的唯一真值：0 = 完全在右侧屏外，1 = 占满全屏。
    // 用单一浮点状态而不是布尔 + 动画，好处是拖拽能直接写它（跟手），
    // 松手再动画吸附，中途随时可以被下一次拖动打断，不会出现两套位置打架。
    var reveal by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val reduceMotion = LocalReduceMotion.current

    fun settleTo(target: Float, fromGesture: Boolean = false, onDone: (() -> Unit)? = null) {
        settleJob?.cancel()
        if (reduceMotion) {
            reveal = target
            onDone?.invoke()
            return
        }
        // miuix-nav：程序化 push / pop 走 500ms NavProgrammaticEasing；
        // 手势松手走临界阻尼低刚度弹簧（NavDriverSpec），保持速度连续性。
        val spec = if (fromGesture) MiuixNavMotion.settleSpring else MiuixNavMotion.programmaticTween<Float>()
        settleJob = scope.launch {
            val anim = Animatable(reveal)
            var finished = false
            fun finishCloseOnce() {
                if (!finished) {
                    finished = true
                    onDone?.invoke()
                }
            }
            anim.animateTo(
                targetValue = target,
                animationSpec = spec
            ) {
                // 进度夹在 [0, 1]：弹簧 / 缓动末端即便有极小过冲也不会把设置页带出屏幕反向露边
                val v = value.coerceIn(0f, 1f)
                reveal = v
                // 收起时等到几乎完全贴屏（退场残差 < 0.2%，约不足 1dp）才移出组合：
                // 原来 3% 就卸载会在最后留下一次可感知的位置跳变；这里保留接近屏外即刻卸载的兜底，
                // 中断重开时也不会卡在「看似主页、实际仍在设置态」的中间态。
                if (target == 0f && v < 0.002f) finishCloseOnce()
            }
            if (target == 0f) finishCloseOnce()
        }
    }

    fun openSettings() {
        if (showSettings) return
        // 上一次收起还没走完时接着当前露出比例推进，避免回到屏外再重滑一次
        if (reveal < 0.001f) reveal = 0f
        showSettings = true
        settleTo(1f)
    }

    fun closeSettings(fromGesture: Boolean = false) {
        if (!showSettings) return
        settleTo(0f, fromGesture) { showSettings = false }
    }

    // 返回键 / 侧边返回：先收浮层，再退设置页，再到「霜记」退回「霜序」，最后才轮到系统退出应用。
    // 之前没有这一层，二级页面按返回会直接 finish() —— 就是「侧边返回总是退出软件」的原因。
    NexioBackHandler(enabled = showAbout || menuTodo != null || showSettings || notesMode) {
        when {
            showAbout -> showAbout = false
            menuTodo != null -> menuTodo = null
            showSettings -> closeSettings()
            notesMode -> notesMode = false
        }
    }

    // 小组件上的 + / 通知里的新建入口：每次外部请求 +1，就弹一次新建面板
    LaunchedEffect(addRequests) {
        if (addRequests > 0) {
            addSessionToken++
            showAdd = true
        }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { prefs.navOrder.size })

    // 左右滑动 → 更新底部导航选中态
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collectLatest { index ->
            prefs.navOrder.getOrNull(index)?.let { selectedPage = it }
        }
    }

    // 拖动排序后 → 分页位置跟随当前页面
    LaunchedEffect(prefs.navOrder) {
        val index = prefs.navOrder.indexOf(selectedPage)
        if (index >= 0 && pagerState.currentPage != index) {
            pagerState.animateScrollToPage(index)
        }
    }

    // 分组模式下先按智能排序排一遍，段内顺序才有意义；排序方式本身只管分段
    val todaySort = prefs.todaySort
    val todayTodos = remember(todos) { sortTodos(todos.filter { it.showInToday }) }
    val todaySections = remember(todayTodos, todaySort, colors) {
        when (todaySort) {
            SORT_PRIORITY_GROUP -> buildSections(todayTodos, colors)
            SORT_KIND_GROUP -> buildKindSections(todayTodos, colors)
            else -> null
        }
    }
    val activeTodos = remember(todos) { sortTodos(todos.filter { !it.done }) }
    val doneTodos = remember(todos) { todos.filter { it.done }.sortedByDescending { it.doneAt } }
    // 打卡任务永远不会有「完成」这一步，放进进度分母会让分母只增不减
    val progressTodos = remember(todos) { todos.filter { !it.isHabit } }
    val progressDone = remember(progressTodos) { progressTodos.count { it.done } }
    val todayDoneCount = remember(todos) {
        val todayStart = startOfDay(System.currentTimeMillis())
        todos.count { it.done && it.doneAt > 0L && startOfDay(it.doneAt) == todayStart }
    }
    // 长期任务里程碑逐项完成：点某一步只切换那一步，全部勾完由数据层自动完成长期任务
    val toggleMilestone: (Todo, Milestone) -> Unit = { todo, milestone ->
        vm.toggleMilestone(todo.id, milestone.id)
    }

    // 底部胶囊栏与宽屏竖排栏共用这两个动作，避免两条导航各写一份逻辑
    fun selectPage(page: String) {
        selectedPage = page
        val index = prefs.navOrder.indexOf(page)
        if (index >= 0) scope.launch { pagerState.animateScrollToPage(index) }
    }

    fun addNewTodo() {
        editingNote = null
        startInNoteMode = false
        addSessionToken++
        showAdd = true
    }

    // 柔光玻璃的背景采样源（SoftGlass LayerBackdrop）：顶栏、底栏、长按浮窗都实时采样这层内容
    val backdrop = rememberGlassBackdrop()

    // 顶栏浮层高度（含状态栏，不含今日页排序行）：各内容页的顶部留白；
    // 首帧先用估算值（状态栏 + 标题区），实测后校正，避免出现一帧跳动
    val density = LocalDensity.current
    var baseChromePx by remember { mutableIntStateOf(0) }
    val fallbackChrome = with(density) {
        WindowInsets.statusBars.getTop(density).toDp() + 88.dp
    }
    val chromeInset: Dp = if (baseChromePx > 0) with(density) { baseChromePx.toDp() } else fallbackChrome
    // 顶栏的玻璃延伸带随当前页切换内容（今日排序 / 全部筛选 / 日历月份导航）
    val currentPage = prefs.navOrder.getOrNull(pagerState.currentPage)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        // 720dp 起走宽屏布局：左侧竖排导航 + 右侧内容。手机横屏也能到 700dp 左右，
        // 所以门槛放在 720dp，避免小折叠屏横过来就换掉底部导航。
        val wide = maxWidth >= 720.dp

        // ---------------------------------------------------------- 主页
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // miuix `NavTransitions.MiuixDefault` 被覆盖页面：向行首视差 25% 宽度 + 轻微 alpha 衰减
                    val p = reveal
                    translationX = -size.width * MiuixNavMotion.CoveredParallaxFraction * p
                    alpha = 1f - MiuixNavMotion.CoveredAlphaFalloff * p
                    // 背景模糊与视差合在同一个图层里，在绘制阶段按进度求值：
                    // - 新建面板：模糊半径跟随面板同一条液化进度（展开渐糊 / 返回随卡片收拢渐清晰），
                    //   不再用 showAdd 布尔硬切 Modifier.blur —— 旧写法返回时背景一直全糊、到弹窗卸载
                    //   那一帧才整层重建模糊层并突然变清晰，既不同步也会掉帧；
                    // - 长按菜单 / 更新弹窗：维持固定 14 / 18dp。
                    val blurDp = when {
                        promptOn -> 18f
                        menuTodo != null -> 14f
                        showAdd -> 14f * liquidCardBackdropBlur(addLiquidProgress.value)
                        else -> 0f
                    }
                    renderEffect = if (blurDp > 0.05f) {
                        val blurPx = blurDp.dp.toPx()
                        BlurEffect(blurPx, blurPx, TileMode.Clamp)
                    } else {
                        null
                    }
                }
                // 背景是纯色底面：不再铺径向光晕 / 渐变 / 颗粒，玻璃的层次全靠描边、高光与投影
    ) {
            // 内容层铺满整屏（含状态栏下方），顶栏以柔光玻璃浮在其上；
            // 滚动内容从玻璃下穿过并被实时模糊，这就是「透明柔光」的来源。
            Box(modifier = Modifier.fillMaxSize()) {
                // 「霜序」（待办）与「霜记」（笔记）同一时刻只保留一套视图：
                // 淡出旧场景会与淡入新场景重叠，两套列表 + 两个 backdrop 采样源同时绘制是切换卡顿的来源。
                // 这里直接换场景，只让新场景用 graphicsLayer 做一次轻量淡入，旧场景立即释放。
                ModeScene(mode = notesMode, animate = sceneAnimate) {
                    if (!notesMode) {
                // 窄屏才有悬浮在列表上的底部导航胶囊：列表底部据此留出胶囊高度
                CompositionLocalProvider(LocalFloatingNavBar provides !wide) {
                Row(modifier = Modifier.fillMaxSize()) {
                if (wide) {
                    WideNavRail(
                        order = prefs.navOrder,
                        selected = selectedPage,
                        onSelect = { selectPage(it) },
                        onAdd = { addNewTodo() },
                        hapticEnabled = prefs.hapticFeedback,
                        onAddBounds = { addButtonBounds = it; addButtonAccent = true },
                        addButtonAlpha = addButtonAlpha,
                        modifier = Modifier.padding(top = chromeInset)
                    )
                }
                Box(modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()) {
                // 玻璃采样源：只录列表内容（铺到顶栏下方）；导航胶囊是兄弟节点，不参与录制
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassBackdropSource(backdrop)
                        .background(colors.background)
                ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    when (prefs.navOrder.getOrNull(pageIndex)) {
                        Pages.TODAY -> CenteredContent(wide) {
                        TodoListScreen(
                            todos = todayTodos,
                            sections = todaySections,
                            emptyText = "今日清空，霜序安宁",
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            onToggleMilestone = toggleMilestone,
                            modifier = Modifier.fillMaxSize(),
                            // 顶栏浮层（标题 + 玻璃延伸带）之下开始：首条位置与旧版一致，列表可滚到玻璃下
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = chromeInset + HomeHeaderBandHeight,
                                bottom = rememberListBottomInset()
                            )
                        )
                        }
                        Pages.ALL -> CenteredContent(wide) {
                        AllTodosScreen(
                            todos = activeTodos,
                            filter = allFilter,
                            grouped = allGrouped,
                            emptyText = "还没有待办，点右下角添加",
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            onToggleMilestone = toggleMilestone,
                            modifier = Modifier.fillMaxSize(),
                            // 与今日页一致：列表从顶栏玻璃带下方滚过，顶部留白 = 顶栏 + 玻璃延伸带
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = chromeInset + HomeHeaderBandHeight + 2.dp,
                                bottom = rememberListBottomInset()
                            )
                        )
                        }
                        Pages.DONE -> CenteredContent(wide) {
                        DoneScreen(
                            doneTodos = doneTodos,
                            totalCount = progressTodos.size,
                            todayDoneCount = todayDoneCount,
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            onToggleMilestone = toggleMilestone,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = chromeInset + HomeHeaderBandHeight + 2.dp,
                                bottom = rememberListBottomInset()
                            )
                        )
                        }
                        Pages.CALENDAR -> CalendarScreen(
                            todos = todos,
                            monthOffset = calMonthOffset,
                            onMonthOffsetChange = { calMonthOffset = it },
                            selectedDay = calSelectedDay,
                            onSelectedDayChange = { calSelectedDay = it },
                            collapsed = calCollapsed,
                            onCollapsedChange = { calCollapsed = it },
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            onToggleMilestone = toggleMilestone,
                            topInset = chromeInset + HomeHeaderBandHeight,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Unit
                    }
                }
                }

                if (!wide) {
                    // 悬浮导航栏：叠在列表上方，实时背景模糊的柔光玻璃
                    DraggableNavBar(
                        order = prefs.navOrder,
                        selected = selectedPage,
                        onSelect = { selectPage(it) },
                        onAdd = { addNewTodo() },
                        hapticEnabled = prefs.hapticFeedback,
                        backdrop = backdrop,
                        onAddBounds = { addButtonBounds = it; addButtonAccent = false },
                        addButtonAlpha = addButtonAlpha,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
                }
                }
                }
                } else {
                    CenteredContent(wide) {
                    // 霜记列表同样铺到顶栏下方，玻璃能吃到滚动中的笔记卡片
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .glassBackdropSource(backdrop)
                            .background(colors.background)
                    ) {
                    NoteScreen(
                        notes = notes,
                        onEdit = {
                            editingNote = it
                            startInNoteMode = true
                            showAdd = true
                        },
                        onDelete = { vm.deleteNote(it) },
                        onTogglePin = { vm.toggleNotePin(it) },
                        onAdd = {
                            editingNote = null
                            startInNoteMode = true
                            addSessionToken++
                            showAdd = true
                        },
                        onAddBounds = { addButtonBounds = it; addButtonAccent = false },
                        addButtonAlpha = addButtonAlpha,
                        backdrop = backdrop,
                        topInset = chromeInset,
                        modifier = Modifier.fillMaxSize()
                    )
                    }
                    }
                }
                }

                // 顶栏浮层：实时模糊下方内容的柔光玻璃（状态栏 → 顶栏 → 今日排序行）
                SoftGlassTopChrome(
                    backdrop = backdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 基础 chrome：状态栏 + 标题行（+ 更新横幅）；实测高度供内容页做顶部留白
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { baseChromePx = it.height }
                        ) {
                            HomeTopBar(
                                subtitle = formatFullDate(System.currentTimeMillis()),
                                progress = if (notesMode) "共 ${notes.size} 条笔记"
                                else "已完成 $progressDone/${progressTodos.size}",
                                notesMode = notesMode,
                                onToggleMode = { notesMode = !notesMode },
                                onSettings = { openSettings() },
                                backdrop = backdrop
                            )

                            // 自动检查到新版时的一行提示；点开是弹窗，点「稍后」就不再出现，直到下次手动检查
                            AnimatedVisibility(
                                visible = updateState.showBanner,
                                enter = miuixMorphEnter(reduceMotion),
                                exit = miuixMorphExit(reduceMotion)
                            ) {
                                UpdateBanner(
                                    version = updateState.info?.versionName.orEmpty(),
                                    onOpen = { updateVm.openPrompt() },
                                    onDismiss = { updateVm.dismissBanner() }
                                )
                            }
                        }
                        // 顶栏玻璃延伸带：今日 / 全部 / 已完成 / 日历四页统一 38dp 高、同一位置；
                        // 各页把自己的顶栏控件放在这里（今日排序胶囊 / 全部筛选带 / 日历月份导航），
                        // 列表内容从它下方滚过（各页 contentPadding top = chromeInset + 38dp）
                        if (!notesMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(HomeHeaderBandHeight)
                                    .padding(start = if (wide) 96.dp else 0.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CenteredContent(wide) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(HomeHeaderBandHeight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (currentPage) {
                                            Pages.TODAY -> TodaySortBar(
                                                mode = todaySort,
                                                onSelect = { vm.setTodaySortMode(it) },
                                                backdrop = backdrop
                                            )
                                            Pages.ALL -> AllTagFilterBar(
                                                todos = activeTodos,
                                                filter = allFilter,
                                                grouped = allGrouped,
                                                onFilter = { allFilter = it },
                                                onToggleGrouped = { allGrouped = !allGrouped }
                                            )
                                            Pages.CALENDAR -> CalendarNavBar(
                                                monthOffset = calMonthOffset,
                                                selectedDay = calSelectedDay,
                                                todos = todos,
                                                collapsed = calCollapsed,
                                                toggleEnabled = !wide,
                                                onPrevMonth = { calMonthOffset -= 1 },
                                                onNextMonth = { calMonthOffset += 1 },
                                                onToggleCollapsed = { calCollapsed = !calCollapsed }
                                            )
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 变暗遮罩：让被推开的首页后退一层，点空白处也能返回
        if (reveal > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f * reveal))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { if (showSettings) closeSettings() }
            )
        }

        // ---------------------------------------------------------- 设置页（自右推入）
        if (showSettings) {
            val pushed = 1f - reveal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = size.width * pushed }
                    .then(if (promptOn) Modifier.blur(18.dp) else Modifier)
            ) {
                // 左缘投影：画在页面左外侧，不参与裁剪；推到满屏时自然移出屏幕
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val w = 26.dp.toPx()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Black.copy(alpha = 0.20f * pushed),
                                    1f to Color.Transparent,
                                    startX = -w,
                                    endX = 0f
                                ),
                                topLeft = Offset(-w, 0f),
                                size = Size(w, size.height)
                            )
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(
                            NexioCornerShape(topStart = (26f * pushed).dp, topEnd = 0.dp, bottomEnd = 0.dp, bottomStart = (26f * pushed).dp)
                        )
                ) {
                    SettingsScreen(
                        vm = vm,
                        onBack = { closeSettings() },
                        onOpenAbout = { showAbout = true },
                        onOpenTutorial = { tutorialVm.open(auto = false) }
                    )
                }
            }

            // 左侧边缘右滑返回：只接管 28dp 边缘、且从返回按钮下方开始，
            // 页面里的滑杆、列表纵向滚动和左上角返回按钮都不会被抢走
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(28.dp)
                    .padding(top = 88.dp)
                    .pointerInput(widthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { settleJob?.cancel() },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                reveal = (reveal - dragAmount / widthPx).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                if (reveal < 0.72f) closeSettings(fromGesture = true) else settleTo(1f, fromGesture = true)
                            },
                            onDragCancel = {
                                if (reveal < 0.72f) closeSettings(fromGesture = true) else settleTo(1f, fromGesture = true)
                            }
                        )
                    }
            )
        }

        if (showAdd) {
            AddTodoDialog(
                initial = editingTodo,
                initialNote = editingNote,
                startInNote = startInNoteMode,
                addOrigin = addButtonBounds,
                addOriginAccent = addButtonAccent,
                openSignal = addSessionToken,
                liquidProgress = addLiquidProgress,
                customTags = prefs.customTags,
                onAddCustomTag = vm::addCustomTag,
                onDismiss = { closeAddPanel() },
                onConfirmNote = { draft ->
                    if (draft.id == null) {
                        vm.addNote(
                            title = draft.title,
                            content = draft.content,
                            tags = draft.tags,
                            pinned = draft.pinned
                        )
                    } else {
                        vm.findNote(draft.id)?.let { current ->
                            vm.updateNote(
                                current.copy(
                                    title = draft.title,
                                    content = draft.content,
                                    tags = draft.tags,
                                    pinned = draft.pinned
                                )
                            )
                        }
                    }
                    closeAddPanel()
                },
                onConfirm = { draft ->
                    if (draft.id == null) {
                        vm.add(
                            title = draft.title,
                            note = draft.note,
                            dueAt = draft.dueAt,
                            priority = draft.priority,
                            startAt = draft.startAt,
                            endAt = draft.endAt,
                            allDay = draft.allDay,
                            reminderMinutes = draft.reminderMinutes,
                            repeatRule = draft.repeatRule,
                            tags = draft.tags,
                            pinned = draft.pinned,
                            kind = draft.kind,
                            spanStartDay = draft.spanStartDay,
                            spanEndDay = draft.spanEndDay,
                            remindMinuteOfDay = draft.remindMinuteOfDay,
                            alarmStyle = draft.alarmStyle,
                            milestones = draft.milestones
                        )
                    } else {
                        vm.find(draft.id)?.let { current ->
                            vm.update(
                                current.copy(
                                    title = draft.title,
                                    note = draft.note,
                                    dueAt = draft.dueAt,
                                    startAt = draft.startAt,
                                    endAt = draft.endAt,
                                    allDay = draft.allDay,
                                    priority = draft.priority,
                                    reminderMinutes = draft.reminderMinutes,
                                    repeatRule = draft.repeatRule,
                                    tags = draft.tags,
                                    pinned = draft.pinned,
                                    kind = draft.kind,
                                    spanStartDay = draft.spanStartDay,
                                    spanEndDay = draft.spanEndDay,
                                    remindMinuteOfDay = if (draft.remindMinuteOfDay >= 0) {
                                        draft.remindMinuteOfDay
                                    } else null,
                                    alarmStyle = draft.alarmStyle,
                                    milestones = draft.milestones.takeIf { it.isNotEmpty() }
                                )
                            )
                        }
                    }
                    closeAddPanel()
                }
            )
        }

        menuTodo?.let { todo ->
            TodoActionMenu(
                todo = todo,
                onEdit = {
                    openEditor(todo)
                    menuTodo = null
                },
                onDuplicate = {
                    vm.duplicate(todo.id)
                    menuTodo = null
                },
                onDelete = {
                    vm.delete(todo.id)
                    menuTodo = null
                },
                onDismiss = { menuTodo = null },
                // 长按浮窗的柔光玻璃底：复用首页列表的实时内容采样源，把浮窗背后的卡片模糊铺进来
                backdrop = backdrop
            )
        }

        // ---------------------------------------------------------- 关于软件（压在最上层）
        AnimatedVisibility(
            visible = showAbout,
            modifier = Modifier.then(if (promptOn) Modifier.blur(18.dp) else Modifier),
            // miuix `MiuixDefault`：下一级页面自尾部整屏宽度滑入（500ms NavProgrammaticEasing），无淡入
            enter = if (reduceMotion) EnterTransition.None
            else slideInHorizontally(animationSpec = MiuixNavMotion.programmaticTween()) { it },
            exit = if (reduceMotion) ExitTransition.None
            else slideOutHorizontally(animationSpec = MiuixNavMotion.programmaticTween()) { it }
        ) {
            AboutScreen(vm = updateVm, onBack = { showAbout = false })
        }

        // ---------------------------------------------------------- 更新提醒弹窗
        // 教程在时不叠弹窗：一次只让用户处理一件事，教程关掉后弹窗会自己出现。
        if (promptOn) {
            UpdatePromptDialog(
                versionName = updateState.info?.versionName.orEmpty(),
                publishedAt = updateState.info?.publishedAt.orEmpty(),
                lines = updateState.noteLines,
                downloading = updateState.downloading,
                progress = updateState.progress,
                error = updateState.error,
                installBlocked = updateState.installBlocked,
                onDownload = { updateVm.download() },
                onCancelDownload = { updateVm.cancelDownload() },
                onInstallAgain = { updateVm.reinstallIfReady() },
                onClose = { updateVm.dismissPrompt() },
                onSuppressToday = { updateVm.suppressPromptToday() },
                onIgnore = { updateVm.ignoreVersion() }
            )
        }

        // ---------------------------------------------------------- 功能导览（最上层）
        if (tutorialVisible) {
            TutorialOverlay(steps = tutorialSteps, onFinish = { tutorialVm.finish() })
        }
    }
}

/**
 * 场景切换容器。
 *
 * 在 Box 里直接调 AnimatedVisibility 会撞上 ColumnScope 的同名扩展（外层有个 Column 的
 * 隐式接收者在作用域内），编译器会选中扩展然后报「不能在隐式接收者上调用」。
 * 包一层普通函数，函数体里不再有 ColumnScope，解析到的是顶层版本。
 */
/** 发现新版本时的一行提示：不打断当前操作，点右侧进入关于页，点 × 本次不再提示 */
@Composable
private fun UpdateBanner(version: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp)
            .height(44.dp)
            .clip(NexioCornerShape(14.dp))
            .background(colors.accentSoft)
            .clickable { onOpen() }
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            NexioIcons.SystemUpdate,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "发现新版本 $version",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.accent,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "去更新",
            style = MaterialTheme.typography.labelLarge,
            color = colors.accent,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(NexioCapsuleShape)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                NexioIcons.Close,
                contentDescription = "稍后",
                tint = colors.accent.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * 「霜序」/「霜记」场景容器：同一时刻只挂一套视图（避免双列表 + 双采样源同时绘制的掉帧）。
 *
 * 页面切换直接照搬 miuix `NavTransitions.MiuixDefault` 的进入页：
 * 新页面从尾部整屏宽度滑入（500ms `NavProgrammaticEasing`，只写 graphicsLayer 的 translationX，
 * 不触发布局）；切换回「霜序」时反向滑入。减弱动态时直接落位。
 */
@Composable
private fun ModeScene(
    mode: Boolean,
    animate: Boolean,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    key(mode) {
        val progress = remember { Animatable(if (!animate || reduceMotion) 1f else 0f) }
        LaunchedEffect(Unit) {
            if (progress.value < 1f) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = MiuixNavMotion.programmaticTween<Float>()
                )
            }
        }
        val direction = if (mode) 1f else -1f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = direction * size.width * (1f - progress.value)
                }
        ) {
            content()
        }
    }
}

/**
 * 今日页右上角的排序开关。
 *
 * 做成轻胶囊而不是列表顶部的整条工具条：排序不是每天都要调的东西，
 * 常驻一行会白白吃掉第一屏的纵向空间，缩成右上角一个词就够了。
 */
@Composable
private fun TodaySortBar(mode: Int, onSelect: (Int) -> Unit, backdrop: GlassBackdrop? = null) {
    val colors = LocalShuangxuColors.current
    var expanded by remember { mutableStateOf(false) }
    val current = SORT_MODES.firstOrNull { it.first == mode } ?: SORT_MODES[0]
    val reduceMotion = LocalReduceMotion.current
    val sortInteraction = remember { MutableInteractionSource() }
    val sortScale = rememberNexioPressScale(sortInteraction, pressedScale = 0.95f)
    // 菜单展开时排序图标翻转半圈：与弹出面板同一颗 miuix popupMorph 弹簧（0.82 / 0.33s）
    val iconTurn by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else MiuixPopupMotion.morph(),
        label = "miuix-sort-icon-turn"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            // 排序胶囊：与顶栏按钮同一套 SoftGlass 柔光玻璃（采样列表内容）
            AppleGlassSurface(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = sortScale
                        scaleY = sortScale
                    }
                    .clickable(interactionSource = sortInteraction, indication = null) { expanded = true },
                radius = 14.dp,
                capsule = true,
                glowEnabled = true,
                backdrop = backdrop,
                blurRadius = 6.dp,
                shaderKey = "shuangxu_top_sort_pill",
                tone = com.haooz.softglass.glass.BrightTone,
                fill = com.haooz.softglass.glass.ThemeFill,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = NexioIcons.SwapVert,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer { rotationZ = iconTurn }
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = current.second,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
            }

            // miuix ListPopup 动效（缩放 0.15→1、200/150ms 透明度），不再走 Material3 DropdownMenu
            NexioPopupMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(212.dp),
                containerColor = colors.surfaceStrong
            ) {
                SORT_MODES.forEach { option ->
                    val selected = option.first == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expanded = false
                                // 点当前项只是关掉菜单，不必写一次盘
                                if (!selected) onSelect(option.first)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.second,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) colors.accent else colors.textPrimary
                            )
                            Text(
                                text = option.third,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = NexioIcons.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    subtitle: String,
    progress: String,
    notesMode: Boolean,
    onToggleMode: () -> Unit,
    onSettings: () -> Unit,
    backdrop: GlassBackdrop? = null
) {
    val colors = LocalShuangxuColors.current
    // 顶部通栏：小米风格无边框，直接与纯色底面融合，不铺表面、不描边
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            TitleFlipButton(notesMode = notesMode, onClick = onToggleMode)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Text(progress, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Spacer(Modifier.width(12.dp))
        val gearInteraction = remember { MutableInteractionSource() }
        // 设置齿轮：与顶栏排序胶囊同一套 SoftGlass 柔光玻璃，圆形连续胶囊
        AppleGlassSurface(
            modifier = Modifier
                .size(40.dp)
                .clickable(interactionSource = gearInteraction, indication = null) { onSettings() },
            radius = 20.dp,
            capsule = true,
            glowEnabled = true,
            interactionSource = gearInteraction,
            backdrop = backdrop,
            blurRadius = 6.dp,
            shaderKey = "shuangxu_top_settings_gear",
            tone = com.haooz.softglass.glass.BrightTone,
            fill = com.haooz.softglass.glass.ThemeFill
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(NexioIcons.Settings, contentDescription = "设置", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * 「霜序 ⇄ 霜记」标题按钮。
 *
 * 「霜」字始终不动，只有第二个字在两个词之间翻转 —— 这是一个词的两个形态，
 * 不是两个不同页面的标题，所以只换一个字能让人一眼看出「还在同一个地方」。
 */
@Composable
private fun TitleFlipButton(notesMode: Boolean, onClick: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.96f)
    // Nexio 大标题：32sp、Medium 字重，不做超粗黑体
    val style = MaterialTheme.typography.displaySmall

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                // 锚在左端：放大缩小时左边缘不跟着晃
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        verticalAlignment = Alignment.Bottom
    ) {
        Text(text = "霜", style = style, color = colors.textPrimary)
        FlipGlyph(flipped = notesMode, style = style, color = colors.textPrimary)
    }
}

/**
 * 一个字的两层叠放：替换旧版 3D 翻牌，改为 miuix `TopAppBar` 小标题的进出场 ——
 * 20dp 位移 + 透明度，出现走 `folmeSpring(1.0, 0.30s)`，消失走 `folmeSpring(1.0, 0.15s)`。
 * 两层始终存在，避免切换时重组文字节点。
 */
@Composable
private fun FlipGlyph(
    flipped: Boolean,
    style: TextStyle,
    color: Color
) {
    val reduceMotion = LocalReduceMotion.current
    val shown = remember { Animatable(if (flipped) 1f else 0f) }
    val hidden = remember { Animatable(if (flipped) 0f else 1f) }
    LaunchedEffect(flipped) {
        if (reduceMotion) {
            shown.snapTo(if (flipped) 1f else 0f)
            hidden.snapTo(if (flipped) 0f else 1f)
        } else {
            val showSpec = MiuixNavMotion.titleShow<Float>()
            val hideSpec = MiuixNavMotion.titleHide<Float>()
            launch { shown.animateTo(if (flipped) 1f else 0f, if (flipped) showSpec else hideSpec) }
            launch { hidden.animateTo(if (flipped) 0f else 1f, if (flipped) hideSpec else showSpec) }
        }
    }
    Box {
        GlyphLayer(text = "序", progress = hidden.value, style = style, color = color)
        GlyphLayer(text = "记", progress = shown.value, style = style, color = color)
    }
}

@Composable
private fun GlyphLayer(
    text: String,
    progress: Float,
    style: TextStyle,
    color: Color
) {
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.graphicsLayer {
            val t = progress.coerceIn(0f, 1f)
            alpha = t
            translationY = (1f - t) * MiuixNavMotion.TitleOffsetDp.dp.toPx()
        }
    )
}
