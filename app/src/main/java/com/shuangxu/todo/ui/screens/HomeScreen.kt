package com.shuangxu.todo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
import com.shuangxu.todo.ui.glass.rememberGlassBackdrop
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.NexioMotion
import com.shuangxu.todo.ui.theme.ShuangxuColors
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.LocalFloatingNavBar
import com.shuangxu.todo.ui.util.rememberListBottomInset
import com.shuangxu.todo.util.formatFullDate
import com.shuangxu.todo.viewmodel.MainViewModel
import com.shuangxu.todo.viewmodel.TutorialViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 今日页排序方式。
 *
 * 0 智能：置顶 → 有时间在前 → 时间先后 → 优先级。日常最顺手，大多数时候不用改。
 * 1 优先级：置顶 → 高 / 中 / 低 → 时间。事情杂但时间松时，先看要紧的。
 * 2 分组：按优先级分区，每区带小标题，区里仍按时间走。一眼看清今天由什么构成。
 */
private const val SORT_SMART = 0
private const val SORT_PRIORITY = 1
private const val SORT_SECTION = 2

/** 三档排序的文案：值 / 名称 / 一句话说明 */
private val SORT_MODES = listOf(
    Triple(SORT_SMART, "智能排序", "按时间先后，到点要紧的靠前"),
    Triple(SORT_PRIORITY, "优先级优先", "高 → 中 → 低，同级看时间"),
    Triple(SORT_SECTION, "按优先级分组", "分出置顶与三级，各带小标题")
)

private fun sortTodos(list: List<Todo>, mode: Int = SORT_SMART): List<Todo> =
    if (mode == SORT_PRIORITY) {
        list.sortedWith(
            compareByDescending<Todo> { it.pinned }
                .thenBy { it.priority }
                .thenBy { it.primaryTime == 0L }
                .thenBy { it.primaryTime }
                .thenByDescending { it.createdAt }
        )
    } else {
        list.sortedWith(
            compareByDescending<Todo> { it.pinned }
                .thenBy { it.primaryTime == 0L }
                .thenBy { it.primaryTime }
                .thenBy { it.priority }
                .thenByDescending { it.createdAt }
        )
    }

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
 * 把已排好序的今日列表切成「置顶 / 高 / 中 / 低」几段。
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

    fun settleTo(target: Float, onDone: (() -> Unit)? = null) {
        settleJob?.cancel()
        if (reduceMotion) {
            reveal = target
            onDone?.invoke()
            return
        }
        settleJob = scope.launch {
            val anim = Animatable(reveal)
            anim.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 360f)
            ) {
                reveal = value
                // 收起时一接近屏外就把设置页移出组合：这样即便动画被下一次点击打断，
                // 也不会卡在「看起来是主页、实际仍处于设置态、按返回没反应」的中间态。
                if (target == 0f && value < 0.03f) onDone?.invoke()
            }
            if (target == 0f) onDone?.invoke()
        }
    }

    fun openSettings() {
        if (showSettings) return
        // 上一次收起还没走完时接着当前露出比例推进，避免回到屏外再重滑一次
        if (reveal < 0.001f) reveal = 0f
        showSettings = true
        settleTo(1f)
    }

    fun closeSettings() {
        if (!showSettings) return
        settleTo(0f) { showSettings = false }
    }

    // 返回键 / 侧边返回：先收浮层，再退设置页，再到「霜记」退回「霜序」，最后才轮到系统退出应用。
    // 之前没有这一层，二级页面按返回会直接 finish() —— 就是「侧边返回总是退出软件」的原因。
    BackHandler(enabled = showAbout || menuTodo != null || showSettings || notesMode) {
        when {
            showAbout -> showAbout = false
            menuTodo != null -> menuTodo = null
            showSettings -> closeSettings()
            notesMode -> notesMode = false
        }
    }

    // 小组件上的 + / 通知里的新建入口：每次外部请求 +1，就弹一次新建面板
    LaunchedEffect(addRequests) {
        if (addRequests > 0) showAdd = true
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

    // 分组模式下先按时间排一遍，段内顺序才有意义；排序方式本身只管分段
    val todaySort = prefs.todaySort
    val todayTodos = remember(todos, todaySort) {
        sortTodos(
            todos.filter { it.showInToday },
            if (todaySort == SORT_SECTION) SORT_SMART else todaySort
        )
    }
    val todaySections = if (todaySort == SORT_SECTION) buildSections(todayTodos, colors) else null
    val activeTodos = remember(todos) { sortTodos(todos.filter { !it.done }) }
    val doneTodos = remember(todos) { todos.filter { it.done }.sortedByDescending { it.doneAt } }
    // 打卡任务永远不会有「完成」这一步，放进进度分母会让分母只增不减
    val progressTodos = remember(todos) { todos.filter { !it.isHabit } }
    val progressDone = remember(progressTodos) { progressTodos.count { it.done } }

    // 底部胶囊栏与宽屏竖排栏共用这两个动作，避免两条导航各写一份逻辑
    fun selectPage(page: String) {
        selectedPage = page
        val index = prefs.navOrder.indexOf(page)
        if (index >= 0) scope.launch { pagerState.animateScrollToPage(index) }
    }

    fun addNewTodo() {
        editingNote = null
        startInNoteMode = false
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
    val todayPageActive = !notesMode && prefs.navOrder.getOrNull(pagerState.currentPage) == Pages.TODAY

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
                    // 设置页推进时主页轻微左移 + 缩小 + 起圆角，形成前后层次（iOS push 的视差）
                    val p = reveal
                    translationX = -size.width * 0.06f * p
                    val s = 1f - 0.045f * p
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    if (p > 0.001f) {
                        shape = RoundedCornerShape((22f * p).dp)
                        clip = true
                    } else {
                        clip = false
                    }
                }
                // 背景是纯色底面：不再铺径向光晕 / 渐变 / 颗粒，玻璃的层次全靠描边、高光与投影
                .then(if (menuTodo != null || promptOn || showAdd) Modifier.blur(if (promptOn) 18.dp else 14.dp) else Modifier)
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
                            modifier = Modifier.fillMaxSize(),
                            // 顶栏浮层（+ 今日排序行 30dp）之下开始：首条位置与旧版一致，列表可滚到玻璃下
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = chromeInset + 38.dp,
                                bottom = rememberListBottomInset()
                            )
                        )
                        }
                        Pages.ALL -> CenteredContent(wide) {
                        AllTodosScreen(
                            todos = activeTodos,
                            emptyText = "还没有待办，点右下角添加",
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            modifier = Modifier.padding(top = chromeInset)
                        )
                        }
                        Pages.DONE -> CenteredContent(wide) {
                        TodoListScreen(
                            todos = doneTodos,
                            emptyText = "已完成的事项会出现在这里",
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            modifier = Modifier.padding(top = chromeInset)
                        )
                        }
                        Pages.CALENDAR -> CalendarScreen(
                            todos = todos,
                            onToggle = vm::toggle,
                            onLongClick = { menuTodo = it },
                            onEdit = { openEditor(it) },
                            onDuplicate = { vm.duplicate(it.id) },
                            onDelete = { vm.delete(it.id) },
                            modifier = Modifier.padding(top = chromeInset)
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
                            showAdd = true
                        },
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
                                enter = expandVertically(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                                    fadeIn(animationSpec = NexioMotion.tweenMedium),
                                exit = shrinkVertically(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)) +
                                    fadeOut(animationSpec = NexioMotion.tweenFast)
                            ) {
                                UpdateBanner(
                                    version = updateState.info?.versionName.orEmpty(),
                                    onOpen = { updateVm.openPrompt() },
                                    onDismiss = { updateVm.dismissBanner() }
                                )
                            }
                        }
                        // 今日页排序开关：坐落在顶栏玻璃的延伸带里，列表从它下方滚过
                        if (todayPageActive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (wide) 96.dp else 0.dp)
                            ) {
                                CenteredContent(wide) {
                                    TodaySortBar(
                                        mode = todaySort,
                                        onSelect = { vm.setTodaySortMode(it) },
                                        backdrop = backdrop
                                    )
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
                            RoundedCornerShape(
                                topStart = (26f * pushed).dp,
                                bottomStart = (26f * pushed).dp
                            )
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
                                if (reveal < 0.72f) closeSettings() else settleTo(1f)
                            },
                            onDragCancel = {
                                if (reveal < 0.72f) closeSettings() else settleTo(1f)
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
                            alarmStyle = draft.alarmStyle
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
                                    alarmStyle = draft.alarmStyle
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
            enter = slideInHorizontally(animationSpec = tween(260, easing = FastOutSlowInEasing)) { it } +
                fadeIn(animationSpec = tween(180)),
            exit = slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { it } +
                fadeOut(animationSpec = tween(140))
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
            .clip(RoundedCornerShape(14.dp))
            .background(colors.accentSoft)
            .clickable { onOpen() }
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.SystemUpdate,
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
                .clip(CircleShape)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "稍后",
                tint = colors.accent.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * 「霜序」/「霜记」场景容器：同一时刻只挂一套视图。
 *
 * 旧实现用两个 AnimatedVisibility 交叉淡入淡出，切换期间旧页、新页、两个列表与
 * 两个 backdrop 采样源会同时存在，滚动列表全量绘制导致明显掉帧。
 * 现在切换瞬间直接释放旧场景，新场景只做一次 200ms 的轻量 alpha + 位移淡入：
 * 位移走 graphicsLayer（不触发布局），采样源也始终只有一个。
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
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = progress.value
                    translationY = (1f - progress.value) * 8.dp.toPx()
                    // 只调制透明度，不为淡入分配离屏缓冲，进一步降低切换开销
                    compositingStrategy = CompositingStrategy.ModulateAlpha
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
    val sortInteraction = remember { MutableInteractionSource() }
    val sortScale = rememberNexioPressScale(sortInteraction, pressedScale = 0.95f)
    // 菜单展开时排序图标翻转半圈，暗示「这个开关正在展开」
    val iconTurn by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "sort-icon-turn"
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
                        imageVector = Icons.Rounded.SwapVert,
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

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(212.dp),
                shape = RoundedCornerShape(18.dp),
                containerColor = colors.surfaceStrong
            ) {
                SORT_MODES.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = option.second,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (option.first == mode) colors.accent else colors.textPrimary
                                )
                                Text(
                                    text = option.third,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                            }
                        },
                        trailingIcon = {
                            if (option.first == mode) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            // 点当前项只是关掉菜单，不必写一次盘
                            if (option.first != mode) onSelect(option.first)
                        }
                    )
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
                Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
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
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "title-press"
    )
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
 * 一个字的两层叠放：翻转前半程旧字倒下，后半程新字立起。
 *
 * 两层一直存在（不靠 if 切换），只是 alpha 在中点互换 —— 中点两个字都是 90° 侧边，
 * 几乎是一条线，换层的瞬间看不出来，因此不会出现「闪一下」。
 */
@Composable
private fun FlipGlyph(
    flipped: Boolean,
    style: TextStyle,
    color: Color
) {
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = if (flipped) 1f else 0f,
        animationSpec = if (reduceMotion) tween(durationMillis = 1)
        else tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "glyph-flip"
    )
    // 0 → 0.5 是旧字倒下，0.5 → 1 是新字立起
    val first = (progress / 0.5f).coerceIn(0f, 1f)
    val second = ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f)

    Box {
        GlyphLayer(
            text = "序",
            rotationX = -90f * first,
            alpha = if (progress < 0.5f) 1f else 0f,
            lift = -0.16f * first,
            style = style,
            color = color
        )
        GlyphLayer(
            text = "记",
            rotationX = 90f * (1f - second),
            alpha = if (progress >= 0.5f) 1f else 0f,
            lift = 0.16f * (1f - second),
            style = style,
            color = color
        )
    }
}

@Composable
private fun GlyphLayer(
    text: String,
    rotationX: Float,
    alpha: Float,
    lift: Float,
    style: TextStyle,
    color: Color
) {
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.graphicsLayer {
            this.rotationX = rotationX
            this.alpha = alpha
            // 轴放在底边：字像纸片一样从下往上翻过去
            transformOrigin = TransformOrigin(0.5f, 1f)
            cameraDistance = 16f * density
            translationY = size.height * lift
        }
    )
}
