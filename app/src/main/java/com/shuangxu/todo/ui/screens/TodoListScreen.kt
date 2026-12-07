package com.shuangxu.todo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.components.EmptyState
import com.shuangxu.todo.ui.components.TodoItemCard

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
    modifier: Modifier = Modifier,
    /**
     * 外部传进来的滚动状态。日历页要靠它判断有没有在上划，好把月历收成一行；
     * 其余页面不传，就地新建一个即可。
     */
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
) {
    // 同一时刻只展开一张，避免整页同时摊开成一堆详情
    var expandedId by rememberSaveable { mutableStateOf("") }

    if (todos.isEmpty()) {
        EmptyState(text = emptyText, modifier = modifier)
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items = todos, key = { it.id }) { todo ->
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
