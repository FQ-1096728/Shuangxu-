package com.shuangxu.todo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.ui.components.AppleGlassSurface
import com.shuangxu.todo.ui.components.EmptyState
import com.shuangxu.todo.ui.components.LocalBackdropState
import com.shuangxu.todo.ui.components.NoteCard
import com.shuangxu.todo.ui.components.backdropSource
import com.shuangxu.todo.ui.components.rememberBackdropState
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.util.rememberSystemNav

/**
 * 「霜记」页：笔记列表。
 *
 * 与待办页不同，这里没有分页与底部导航 —— 笔记只需要一条时间线，
 * 所以底部只留一个新建按钮。
 */
@Composable
fun NoteScreen(
    notes: List<Note>,
    onEdit: (Note) -> Unit,
    onDelete: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    var expandedId by rememberSaveable { mutableStateOf("") }
    // 三键导航 / 手势导航的底部让位不同，加号按钮与列表末尾都要跟着让
    val nav = rememberSystemNav()
    // 列表内容作为背景模糊源；玻璃圆钮放在源外面（兄弟节点），才能模糊它正下方的笔记卡片
    val backdrop = rememberBackdropState()

    Box(modifier = modifier.fillMaxSize()) {
        if (notes.isEmpty()) {
            EmptyState(text = "还没有笔记，点右下角写一条", icon = Icons.AutoMirrored.Rounded.Notes)
        } else {
            LazyColumn(
                // 笔记列表作为玻璃的背景源：右下角圆钮里透出的就是滑动到这里被模糊的笔记卡片
                modifier = Modifier.fillMaxSize().backdropSource(backdrop),
                // 底部留出加号按钮的位置，否则最后一条会被压在按钮下面
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 84.dp + nav.bottomSpace
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = notes, key = { it.id }) { note ->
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

        // 与主页右下角的加号同款玻璃圆钮，位置也保持一致
        val interaction = remember { MutableInteractionSource() }
        CompositionLocalProvider(LocalBackdropState provides backdrop) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = nav.bottomSpace + 4.dp)
        ) {
            AppleGlassSurface(
                modifier = Modifier
                    .size(56.dp)
                    .clickable(interactionSource = interaction, indication = null) { onAdd() },
                radius = 28.dp,
                glowEnabled = true,
                interactionSource = interaction
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "新建笔记",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        }
    }
}
