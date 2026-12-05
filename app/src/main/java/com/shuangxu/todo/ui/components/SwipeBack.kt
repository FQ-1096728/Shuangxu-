package com.shuangxu.todo.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * 左右滑动返回：用于设置页等二级页面，滑动后回到应用内主页。
 * 不拦截纵向滚动，可与 verticalScroll 共存。
 */
fun Modifier.swipeBack(onBack: () -> Unit): Modifier = pointerInput(Unit) {
    var total = 0f
    detectHorizontalDragGestures(
        onDragStart = { total = 0f },
        onHorizontalDrag = { change, amount ->
            change.consume()
            total += amount
        },
        onDragEnd = {
            if (abs(total) > 90f) onBack()
            total = 0f
        },
        onDragCancel = { total = 0f }
    )
}
