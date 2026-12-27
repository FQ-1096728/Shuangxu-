package com.shuangxu.todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.EmptyState
import com.shuangxu.todo.ui.components.TodoItemCard
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.util.rememberListBottomInset
import com.shuangxu.todo.ui.nexioui.NexioCornerShape

/**
 * 今日页「按优先级分组」模式里的一段。
 *
 * [accent] 由调用方按优先级取色（高红 / 中橙 / 低绿），这里不碰配色表，
 * 分组标题的颜色就不会和应用其它地方的优先级色跑偏。
 */
data class TodoSection(
    val title: String,
    val accent: Color,
    val todos: List<Todo>
)

/**
 * 通用事项列表（今日 / 已完成 / 日历某天共用）。
 *
 * 展开状态放在这里而不是卡片内部：LazyColumn 会回收滚出屏幕的 item，
 * 卡片自己 remember 的话，一滚动回来展开态就没了。
 */
@Composable
fun TodoListScreen(
    todos: List<Todo>,
    emptyText: String,
    onToggle: (String) -> Unit,
    onLongClick: (Todo) -> Unit,
    onEdit: (Todo) -> Unit = {},
    onDuplicate: (Todo) -> Unit = {},
    onDelete: (Todo) -> Unit = {},
    /** 勾选 / 取消长期任务的某个里程碑 */
    onToggleMilestone: (Todo, Milestone) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    /**
     * 外部传进来的滚动状态。日历页要靠它判断有没有在上划，好把月历收成一行；
     * 其余页面不传，就地新建一个即可。
     */
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(
        start = 20.dp,
        end = 20.dp,
        top = 8.dp,
        bottom = rememberListBottomInset()
    ),
    /**
     * 非空时按分组渲染（今日页的「按优先级分组」）。空组会被跳过，
     * 所以传 `sections` 时 [todos] 只用于空态判断之外的地方就不必关心了。
     */
    sections: List<TodoSection>? = null
) {
    // 同一时刻只展开一张，避免整页同时摊开成一堆详情
    var expandedId by rememberSaveable { mutableStateOf("") }

    val visibleSections = sections?.filter { it.todos.isNotEmpty() }
    val isEmpty = visibleSections?.isEmpty() ?: todos.isEmpty()

    if (isEmpty) {
        EmptyState(text = emptyText, modifier = modifier)
        return
    }

    // 平铺与分组共用同一条渲染逻辑，避免两处维护卡片参数。
    // 带 LazyItemScope 接收者：animateItem() 只在这个作用域里可用。
    val row: @Composable LazyItemScope.(Todo) -> Unit = { todo ->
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
            onToggleMilestone = { milestone -> onToggleMilestone(todo, milestone) },
            modifier = Modifier
                .fillMaxWidth()
                .animateItem()
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (visibleSections != null) {
            visibleSections.forEach { section ->
                item(key = "section-${section.title}") {
                    SectionHeader(
                        title = section.title,
                        count = section.todos.size,
                        accent = section.accent
                    )
                }
                items(items = section.todos, key = { it.id }) { todo -> this.row(todo) }
            }
        } else {
            items(items = todos, key = { it.id }) { todo -> this.row(todo) }
        }
    }
}

/** 分组小标题：一根细色条 + 名称 + 条数，尽量轻，不和卡片抢视线 */
@Composable
private fun SectionHeader(title: String, count: Int, accent: Color) {
    val colors = LocalShuangxuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 4.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(
            Modifier
                .width(3.dp)
                .height(12.dp)
                .clip(NexioCornerShape(2.dp))
                .background(accent)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}
