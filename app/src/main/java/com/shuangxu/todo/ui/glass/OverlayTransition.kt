package com.shuangxu.todo.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.shuangxu.todo.ui.theme.MiuixDialogMotion
import com.shuangxu.todo.ui.theme.MiuixSheetMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 底部面板的进入 / 返回统一控制器（DayPickerSheet、TimePickerSheet 等共用）：
 * - 进入：面板沿 miuix SheetMotion 0.9/0.38s 弹簧自底部滑入，遮罩 300ms 减速淡入；
 * - 返回 / 取消 / 确认：临界阻尼弹簧 slideOut（更柔更慢、零回弹）滑回底部 + 遮罩 250ms 淡出，
 *   落位后才执行 action 让父层卸载；
 * - 退场中重复点击 / 返回由 closing 拦截；减弱动态时直接落位 / 卸载。
 */
@Stable
class SheetTransition internal constructor(
    private val scope: CoroutineScope,
    private val reduceMotion: Boolean
) {
    val enter = Animatable(if (reduceMotion) 1f else 0f)
    val dim = Animatable(if (reduceMotion) 1f else 0f)
    var closing by mutableStateOf(false)
        private set

    suspend fun playEnter() {
        if (reduceMotion) return
        coroutineScope {
            launch { dim.animateTo(1f, MiuixSheetMotion.dimEnter) }
            enter.animateTo(1f, MiuixSheetMotion.slide)
        }
    }

    fun dismissThen(action: () -> Unit) {
        if (closing) return
        closing = true
        if (reduceMotion) {
            action()
            return
        }
        scope.launch {
            coroutineScope {
                launch { dim.animateTo(0f, MiuixSheetMotion.dimExit) }
                // 返回用临界阻尼、更慢的 slideOut：柔和不回弹，落位后才卸载
                enter.animateTo(0f, MiuixSheetMotion.slideOut)
            }
            action()
        }
    }
}

@Composable
fun rememberSheetTransition(reduceMotion: Boolean): SheetTransition {
    val scope = rememberCoroutineScope()
    val transition = remember(reduceMotion) { SheetTransition(scope, reduceMotion) }
    LaunchedEffect(transition) { transition.playEnter() }
    return transition
}

/**
 * 已带入场动画的居中对话框（NexioDialogCard）的退场控制：
 * progress 从 1 起步，返回 / 取消时按 miuix DialogMotion.exit（200ms 减速）收回到 0，
 * 落位后再执行 action；入场所依赖的 NexioDialogCard 自带弹簧不变，不会被二次叠加。
 */
@Stable
class DialogExitTransition internal constructor(
    private val scope: CoroutineScope,
    private val reduceMotion: Boolean
) {
    val progress = Animatable(1f)
    var closing by mutableStateOf(false)
        private set

    fun dismissThen(action: () -> Unit) {
        if (closing) return
        closing = true
        if (reduceMotion) {
            action()
            return
        }
        scope.launch {
            progress.animateTo(0f, MiuixDialogMotion.exit)
            action()
        }
    }
}

@Composable
fun rememberDialogExitTransition(reduceMotion: Boolean): DialogExitTransition {
    val scope = rememberCoroutineScope()
    return remember(reduceMotion) { DialogExitTransition(scope, reduceMotion) }
}
