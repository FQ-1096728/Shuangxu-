package com.shuangxu.todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.ViewAgenda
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.EmptyState
import com.shuangxu.todo.ui.components.TodoItemCard
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.rememberListBottomInset

/** 「全部」页筛选态：空串代表不筛选 */
private const val FILTER_ALL = ""

/** 未分类（没有任何标签）。用不可见字符打头，避免和真实标签名撞车 */
private const val FILTER_UNTAGGED = "\u0000untagged"

private const val UNTAGGED_LABEL = "未分类"

/** 标签 → 该标签下的事项数 */
private data class TagStat(val name: String, val count: Int)

/** 分组视图的一段 */
private data class TagGroup(val tag: String, val items: List<Todo>)

private fun isUntagged(todo: Todo): Boolean = todo.tags.none { it.isNotBlank() }

/** 统计每个标签下有多少条未完成事项，按数量降序（同数量按名称，保证顺序稳定） */
private fun buildTagStats(todos: List<Todo>): List<TagStat> {
    val counts = HashMap<String, Int>()
    todos.forEach { todo ->
        // 同一条事项被重复打了同一个标签时只算一次
        todo.tags.filter { it.isNotBlank() }.distinct().forEach { tag ->
            counts[tag] = (counts[tag] ?: 0) + 1
        }
    }
    return counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { TagStat(it.key, it.value) }
}

/**
 * 按首个标签归类。
 * 一条事项可以有多个标签，如果每个分组都放一份，同一件事会在列表里重复出现，
 * 勾掉一处另一处也跟着变，反而更迷惑。所以只在首个标签下出现，卡片上仍显示全部标签。
 */
private fun buildGroups(todos: List<Todo>): List<TagGroup> {
    val map = LinkedHashMap<String, MutableList<Todo>>()
    todos.forEach { todo ->
        val key = todo.tags.firstOrNull { it.isNotBlank() } ?: FILTER_UNTAGGED
        map.getOrPut(key) { mutableListOf() }.add(todo)
    }
    return map.entries
        .map { TagGroup(it.key, it.value) }
        .sortedWith(
            compareBy<TagGroup> { it.tag == FILTER_UNTAGGED }
                .thenByDescending { it.items.size }
                .thenBy { it.tag }
        )
}

/**
 * 「全部」页：横向标签筛选 + 可切换的标签分组视图。
 *
 * @param todos 已排好序的未完成事项，本页只负责筛选与分组，不重新排序
 */
@Composable
fun AllTodosScreen(
    todos: List<Todo>,
    emptyText: String,
    onToggle: (String) -> Unit,
    onLongClick: (Todo) -> Unit,
    onEdit: (Todo) -> Unit = {},
    onDuplicate: (Todo) -> Unit = {},
    onDelete: (Todo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    // 展开状态放列表层：卡片被回收后仍能恢复
    var expandedId by rememberSaveable { mutableStateOf("") }
    var grouped by rememberSaveable { mutableStateOf(false) }

    val tagStats = remember(todos) { buildTagStats(todos) }
    val untaggedCount = remember(todos) { todos.count { isUntagged(it) } }

    // 标签被删除或改名后，筛选条件可能指向一个已经不存在的地方，静默退回「全部」，
    // 否则用户会停在一个永远空着的列表上，又找不到原因
    LaunchedEffect(tagStats, untaggedCount) {
        val stillExists = when (filter) {
            FILTER_ALL -> true
            FILTER_UNTAGGED -> untaggedCount > 0
            else -> tagStats.any { it.name == filter }
        }
        if (!stillExists) filter = FILTER_ALL
    }

    val visible = remember(todos, filter) {
        when (filter) {
            FILTER_ALL -> todos
            FILTER_UNTAGGED -> todos.filter { isUntagged(it) }
            else -> todos.filter { filter in it.tags }
        }
    }
    val groups = remember(visible, grouped) { if (grouped) buildGroups(visible) else emptyList() }

    // 筛选/切换分组后回到顶部：列表变短时沿用旧的滚动位置会停在中段，看起来像出了 bug
    val listState = rememberLazyListState()
    LaunchedEffect(filter, grouped) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 一条标签都没有时这排筛选没有意义，直接不占地方
        if (tagStats.isNotEmpty()) {
            TagFilterBar(
                total = todos.size,
                untaggedCount = untaggedCount,
                tagStats = tagStats,
                filter = filter,
                grouped = grouped,
                onFilter = { filter = it },
                onToggleGrouped = { grouped = !grouped }
            )
        }

        when {
            todos.isEmpty() -> EmptyState(text = emptyText)
            visible.isEmpty() -> EmptyState(
                text = "「${filterLabel(filter)}」下还没有事项",
                icon = Icons.AutoMirrored.Rounded.Label
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = rememberListBottomInset()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (grouped) {
                    groups.forEach { group ->
                        item(key = "hdr-${group.tag}") {
                            TagGroupHeader(tag = group.tag, count = group.items.size)
                        }
                        items(items = group.items, key = { it.id }) { todo ->
                            TodoItemCard(
                                todo = todo,
                                expanded = expandedId == todo.id,
                                onToggle = { onToggle(todo.id) },
                                onExpandChange = { open -> expandedId = if (open) todo.id else "" },
                                onLongClick = { onLongClick(todo) },
                                onEdit = {
                                    expandedId = ""
                                    onEdit(todo)
                                },
                                onDuplicate = { onDuplicate(todo) },
                                onDelete = {
                                    expandedId = ""
                                    onDelete(todo)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            )
                        }
                    }
                } else {
                    items(items = visible, key = { it.id }) { todo ->
                        TodoItemCard(
                            todo = todo,
                            expanded = expandedId == todo.id,
                            onToggle = { onToggle(todo.id) },
                            onExpandChange = { open -> expandedId = if (open) todo.id else "" },
                            onLongClick = { onLongClick(todo) },
                            onEdit = {
                                expandedId = ""
                                onEdit(todo)
                            },
                            onDuplicate = { onDuplicate(todo) },
                            onDelete = {
                                expandedId = ""
                                onDelete(todo)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        )
                    }
                }
            }
        }
    }
}

private fun filterLabel(filter: String): String =
    if (filter == FILTER_UNTAGGED) UNTAGGED_LABEL else filter

@Composable
private fun TagFilterBar(
    total: Int,
    untaggedCount: Int,
    tagStats: List<TagStat>,
    filter: String,
    grouped: Boolean,
    onFilter: (String) -> Unit,
    onToggleGrouped: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            item(key = "f-all") {
                TagChip(
                    text = "全部",
                    count = total,
                    selected = filter == FILTER_ALL,
                    onClick = { onFilter(FILTER_ALL) }
                )
            }
            if (untaggedCount > 0 || filter == FILTER_UNTAGGED) {
                item(key = "f-none") {
                    TagChip(
                        text = UNTAGGED_LABEL,
                        count = untaggedCount,
                        selected = filter == FILTER_UNTAGGED,
                        onClick = {
                            onFilter(if (filter == FILTER_UNTAGGED) FILTER_ALL else FILTER_UNTAGGED)
                        }
                    )
                }
            }
            items(items = tagStats, key = { it.name }) { stat ->
                TagChip(
                    text = stat.name,
                    count = stat.count,
                    selected = filter == stat.name,
                    // 再点一次已选中的标签就取消筛选，不用特意去找「全部」
                    onClick = { onFilter(if (filter == stat.name) FILTER_ALL else stat.name) }
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        GroupToggle(grouped = grouped, onClick = onToggleGrouped)
    }
}

@Composable
private fun TagChip(
    text: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalShuangxuColors.current
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.95f)
    // 选中态切换走色彩过渡 + 按压缩放，比整块瞬间换色更接近 HyperOS 胶囊的手感
    val background by animateNexioColor(
        targetValue = if (selected) colors.accent else colors.miCardAlt,
        durationMillis = 200
    )
    val contentColor by animateNexioColor(
        targetValue = if (selected) Color.White else colors.textPrimary,
        durationMillis = 200
    )
    val countColor by animateNexioColor(
        targetValue = if (selected) Color.White.copy(alpha = 0.72f) else colors.textTertiary,
        durationMillis = 200
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .height(34.dp)
            .clip(shape)
            // Nexio 筛选胶囊：未选中中性灰、选中实心强调蓝，均不描边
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

/** 列表 / 分组的切换。图标与文字都表示「当前所处的视图」，点击切换到另一种 */
@Composable
private fun GroupToggle(grouped: Boolean, onClick: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.95f)
    val background by animateNexioColor(
        targetValue = if (grouped) colors.accent else colors.miCardAlt,
        durationMillis = 200
    )
    val contentColor by animateNexioColor(
        targetValue = if (grouped) Color.White else colors.textSecondary,
        durationMillis = 200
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
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (grouped) Icons.Rounded.ViewAgenda else Icons.AutoMirrored.Rounded.Label,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (grouped) "分组" else "标签",
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TagGroupHeader(tag: String, count: Int) {
    val colors = LocalShuangxuColors.current
    val untagged = tag == FILTER_UNTAGGED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (untagged) colors.textTertiary else colors.accent)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = if (untagged) UNTAGGED_LABEL else "#$tag",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary
        )
    }
}
