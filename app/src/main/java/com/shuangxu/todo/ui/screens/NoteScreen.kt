package com.shuangxu.todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.ui.components.AppleGlassSurface
import com.shuangxu.todo.ui.components.EmptyState
import com.shuangxu.todo.ui.components.NoteCard
import com.shuangxu.todo.ui.glass.glassBackdropSource
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape

/** 霜记筛选态：空串代表全部笔记 */
private const val NOTE_FILTER_ALL = ""

/** 未分类（没有任何标签）。用不可见字符打头，避免和真实标签名撞车 */
private const val NOTE_FILTER_UNTAGGED = "\u0000note_untagged"

private const val NOTE_UNTAGGED_LABEL = "未分类"

/** 标签 → 该标签下的笔记数 */
private data class NoteTagStat(val name: String, val count: Int)

private fun noteIsUntagged(note: Note): Boolean = note.tags.none { it.isNotBlank() }

/** 统计每个标签下有多少条笔记，按数量降序（同数量按名称，保证顺序稳定） */
private fun buildNoteTagStats(notes: List<Note>): List<NoteTagStat> {
    val counts = HashMap<String, Int>()
    notes.forEach { note ->
        // 同一条笔记被重复打了同一个标签时只算一次
        note.tags.filter { it.isNotBlank() }.distinct().forEach { tag ->
            counts[tag] = (counts[tag] ?: 0) + 1
        }
    }
    return counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { NoteTagStat(it.key, it.value) }
}

private fun noteFilterLabel(filter: String): String =
    if (filter == NOTE_FILTER_UNTAGGED) NOTE_UNTAGGED_LABEL else filter

/**
 * 「霜记」页：笔记列表 + 按标签分类查看。
 *
 * 与待办页不同，这里没有分页与底部导航 —— 笔记只需要一条时间线，
 * 所以底部只留一个新建按钮。标签筛选入口在列表顶部，选中后只展示
 * 对应标签的笔记，并在筛选栏下方明确写出当前筛选状态与条数。
 */
@Composable
fun NoteScreen(
    notes: List<Note>,
    onEdit: (Note) -> Unit,
    onDelete: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onAdd: () -> Unit,
    /** 新建圆钮在窗口里的位置：供新建面板从按钮位置「液化」展开 */
    onAddBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    /** 新建圆钮自身的不透明度来源（0..1）：液化展开时真实按钮淡出，由弹层里的圆钮接棒 */
    addButtonAlpha: () -> Float = { 1f },
    /** 柔光玻璃采样源：与主页底栏圆钮同一套实时玻璃，切到霜记时外观保持一致 */
    backdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    var expandedId by rememberSaveable { mutableStateOf("") }
    var tagFilter by rememberSaveable { mutableStateOf(NOTE_FILTER_ALL) }
    // 三键导航 / 手势导航的底部让位不同，加号按钮与列表末尾都要跟着让
    val nav = rememberSystemNav()

    val tagStats = remember(notes) { buildNoteTagStats(notes) }
    val untaggedCount = remember(notes) { notes.count { noteIsUntagged(it) } }

    // 标签被删掉或改了名后，筛选条件可能指向一个已经不存在的地方：静默退回全部，
    // 否则用户会停在一个永远空着的列表上，又找不到原因
    LaunchedEffect(tagStats, untaggedCount) {
        val stillExists = when (tagFilter) {
            NOTE_FILTER_ALL -> true
            NOTE_FILTER_UNTAGGED -> untaggedCount > 0
            else -> tagStats.any { it.name == tagFilter }
        }
        if (!stillExists) tagFilter = NOTE_FILTER_ALL
    }

    val visibleNotes = remember(notes, tagFilter) {
        when (tagFilter) {
            NOTE_FILTER_ALL -> notes
            NOTE_FILTER_UNTAGGED -> notes.filter { noteIsUntagged(it) }
            else -> notes.filter { tagFilter in it.tags }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 采样源只录「背景 + 列表 / 空态」；右下角新建圆钮是 drawBackdrop 玻璃节点，
        // 必须留在采样源之外——放进被录制的子树会让玻璃采样到自己正在录制的图层，
        // 从霜序切到霜记时直接闪退。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.glassBackdropSource(backdrop) else Modifier)
                .background(colors.background)
        ) {
        if (notes.isEmpty()) {
            EmptyState(
                text = "还没有笔记，点右下角写一条",
                icon = NexioIcons.Notes,
                modifier = Modifier.padding(top = topInset)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // 底部留出加号按钮的位置，否则最后一条会被压在按钮下面
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    // 顶栏是浮在内容上的柔光玻璃：列表铺到顶栏下方，用顶部内边距保持首条位置不变
                    top = 8.dp + topInset,
                    bottom = 84.dp + nav.bottomSpace
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "note-tag-filter") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NoteTagFilterBar(
                            total = notes.size,
                            untaggedCount = untaggedCount,
                            tagStats = tagStats,
                            filter = tagFilter,
                            onFilter = { next ->
                                tagFilter = next
                                // 切换筛选后收起之前展开的卡片，避免旧展开状态串到新列表
                                expandedId = ""
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        NoteFilterStatus(
                            visibleCount = visibleNotes.size,
                            total = notes.size,
                            filter = tagFilter,
                            onClear = {
                                tagFilter = NOTE_FILTER_ALL
                                expandedId = ""
                            }
                        )
                    }
                }
                if (visibleNotes.isEmpty()) {
                    item(key = "note-filter-empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            val label = noteFilterLabel(tagFilter)
                            EmptyState(
                                text = if (tagFilter == NOTE_FILTER_UNTAGGED) "「$label」下还没有笔记"
                                else "「#$label」下还没有笔记",
                                icon = NexioIcons.Label
                            )
                        }
                    }
                } else {
                    items(items = visibleNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            expanded = expandedId == note.id,
                            onExpandChange = { open -> expandedId = if (open) note.id else "" },
                            onEdit = {
                                expandedId = ""
                                onEdit(note)
                            },
                            onDelete = {
                                expandedId = ""
                                onDelete(note.id)
                            },
                            onTogglePin = { onTogglePin(note.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        )
                    }
                }
            }
        }
        }

        // 与主页右下角的加号同款玻璃圆钮，位置也保持一致
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = nav.bottomSpace + 4.dp)
        ) {
            AppleGlassSurface(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        val v = addButtonAlpha()
                        alpha = v
                        val s = 0.9f + 0.1f * v
                        scaleX = s
                        scaleY = s
                    }
                    .onGloballyPositioned { onAddBounds(it.boundsInWindow()) }
                    .clickable(interactionSource = interaction, indication = null) { onAdd() },
                radius = 28.dp,
                capsule = true,
                glowEnabled = true,
                interactionSource = interaction,
                backdrop = backdrop,
                blurRadius = 6.dp,
                shaderKey = "shuangxu_nav_add_circle",
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = NexioIcons.Add,
                        contentDescription = "新建笔记",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * 标签分类入口：顶部一行标题说明 + 横向筛选胶囊。
 * 与「全部」页的标签筛选保持同一套胶囊视觉：未选中中性灰、选中实心强调蓝。
 */
@Composable
private fun NoteTagFilterBar(
    total: Int,
    untaggedCount: Int,
    tagStats: List<NoteTagStat>,
    filter: String,
    onFilter: (String) -> Unit
) {
    val colors = LocalShuangxuColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = NexioIcons.Label,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "按标签分类",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (tagStats.isEmpty()) "暂无标签" else "共 ${tagStats.size} 个标签",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            item(key = "note-f-all") {
                NoteTagChip(
                    text = "全部",
                    count = total,
                    selected = filter == NOTE_FILTER_ALL,
                    onClick = { onFilter(NOTE_FILTER_ALL) }
                )
            }
            if (untaggedCount > 0 || filter == NOTE_FILTER_UNTAGGED) {
                item(key = "note-f-none") {
                    NoteTagChip(
                        text = NOTE_UNTAGGED_LABEL,
                        count = untaggedCount,
                        selected = filter == NOTE_FILTER_UNTAGGED,
                        onClick = {
                            onFilter(
                                if (filter == NOTE_FILTER_UNTAGGED) NOTE_FILTER_ALL else NOTE_FILTER_UNTAGGED
                            )
                        }
                    )
                }
            }
            items(items = tagStats, key = { "note-f-${it.name}" }) { stat ->
                NoteTagChip(
                    text = "#${stat.name}",
                    count = stat.count,
                    selected = filter == stat.name,
                    // 再点一次已选中的标签就取消筛选，不用特意去找「全部」
                    onClick = { onFilter(if (filter == stat.name) NOTE_FILTER_ALL else stat.name) }
                )
            }
        }
    }
}

@Composable
private fun NoteTagChip(
    text: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val shape = NexioCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.95f)
    val background by animateNexioColor(
        targetValue = if (selected) colors.accent else colors.miCardAlt
    )
    val contentColor by animateNexioColor(
        targetValue = if (selected) Color.White else colors.textPrimary
    )
    val countColor by animateNexioColor(
        targetValue = if (selected) Color.White.copy(alpha = 0.72f) else colors.textTertiary
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .height(34.dp)
            .clip(shape)
            .background(background)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor
        )
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = countColor
            )
        }
    }
}

/**
 * 当前筛选状态条：始终明确告诉用户「正在看什么、共有多少条」。
 * 选中标签时用强调色 + 「当前筛选」文案，并提供一键清除筛选。
 */
@Composable
private fun NoteFilterStatus(
    visibleCount: Int,
    total: Int,
    filter: String,
    onClear: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val active = filter != NOTE_FILTER_ALL
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(NexioCapsuleShape)
                    .background(colors.accent)
            )
            Spacer(Modifier.width(7.dp))
            val label = noteFilterLabel(filter)
            val shown = if (filter == NOTE_FILTER_UNTAGGED) label else "#$label"
            Text(
                text = "当前筛选：$shown · 仅显示 $visibleCount 条笔记",
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            val clearInteraction = remember { MutableInteractionSource() }
            val clearScale = rememberNexioPressScale(clearInteraction, pressedScale = 0.94f)
            Text(
                text = "清除筛选",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = clearScale
                        scaleY = clearScale
                    }
                    .clip(NexioCornerShape(9.dp))
                    .background(colors.miCardAlt)
                    .clickable(interactionSource = clearInteraction, indication = null) { onClear() }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        } else {
            Text(
                text = "全部笔记 · 共 $total 条 · 点上方标签可按分类查看",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
