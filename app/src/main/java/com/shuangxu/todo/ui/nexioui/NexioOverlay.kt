package com.shuangxu.todo.ui.nexioui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * 统一弹层入口（对齐 NexioUI `OverlayDialog` 约定）：
 * 业务页面不再直接引用 `androidx.compose.ui.window.Dialog` / `AlertDialog`，
 * 弹窗尺寸、遮罩、返回键和入场样式都由这一层集中承接，
 * 未来替换成 NexioUI 原生 `OverlayDialog` 或增加跨窗口玻璃采样时只改这一处。
 */
@Composable
fun NexioOverlayDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        content()
    }
}

/**
 * 统一返回分发入口（对齐 NexioUI `NavigationBackHandlerFor` 约定）。
 * 页面只声明「返回键要做什么」，预测式返回与手势冲突处理集中在这一层。
 */
@Composable
fun NexioBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit
) {
    BackHandler(enabled = enabled, onBack = onBack)
}
