package com.shuangxu.todo.alarm

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.reminder.TaskAlarmNotifier
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.util.AppLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全屏响铃页。
 *
 * 为什么单独一个 Activity 而不是靠通知横幅：真正的「闹钟」体验是
 * **息屏也要亮起来、锁屏也要盖在最上层**。这只有 Activity（配合
 * `showWhenLocked` + 通知的全屏意图）能做到，通知横幅做不到。
 *
 * 视觉刻意与主应用解耦：这里永远是深色，因为它多半出现在半夜、息屏之后，
 * 跟随应用主题反而会突然亮一大片白。
 */
class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val test = intent.getBooleanExtra(TaskReminderScheduler.EXTRA_TEST, false)
        val id = intent.getStringExtra(TaskReminderScheduler.EXTRA_TODO_ID)
        val todo = id?.let { TodoRepository.get(this).find(it) }

        if (!test && todo == null) {
            AppLog.w("Reminder", "响铃页没有对应事项，直接关闭")
            finish()
            return
        }

        setContent {
            RingPage(
                todo = todo,
                test = test,
                minutes = remember { SimpleDateFormat("HH:mm", Locale.CHINA).format(Date()) },
                onComplete = {
                    if (todo != null) {
                        TodoRepository.get(this).complete(todo.id)
                        TaskAlarmNotifier.cancel(this, todo.id)
                        AppLog.d("Reminder", "响铃页完成：${todo.title}")
                    }
                    if (test) TaskAlarmNotifier.cancel(this, TEST_ID)
                    finish()
                },
                onSnooze = {
                    if (todo != null) {
                        TaskAlarmNotifier.cancel(this, todo.id)
                        TaskReminderScheduler.snooze(this, todo)
                        AppLog.d("Reminder", "响铃页稍后：${todo.title}")
                    }
                    if (test) TaskAlarmNotifier.cancel(this, TEST_ID)
                    finish()
                }
            )
        }
    }

    private companion object {
        /** 与 [TaskAlarmNotifier.showTest] 使用同一条事项 id，才能把测试通知撤掉 */
        const val TEST_ID = "test-alarm"
    }
}

@Composable
private fun RingPage(
    todo: Todo?,
    test: Boolean,
    minutes: String,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    val accent = Color(0xFF7566E8)
    val transition = rememberInfiniteTransition(label = "ring")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(tween(1_400), RepeatMode.Reverse),
        label = "pulse"
    )

    // 返回键等同「稍后」：误触退出不该让提醒从此消失
    BackHandler {
        if (test) onComplete() else onSnooze()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B1730), Color(0xFF0A0812), Color(0xFF000000))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (test) "霜序 · 闹钟试响" else "霜序 · 系统闹钟",
                    fontSize = 12.sp,
                    color = accent,
                    letterSpacing = 1.sp
                )
            }

            Spacer(Modifier.height(26.dp))

            // 呼吸光晕：让静止的页面看得出「还在响」
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                            alpha = 0.9f - (pulse - 1f) * 3f
                        }
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = minutes,
                        fontSize = 62.sp,
                        fontWeight = FontWeight.Light,
                        color = Color(0xFFF4F1FF),
                        lineHeight = 66.sp
                    )
                    Text(
                        text = if (test) "测试提醒" else "该起了",
                        fontSize = 13.sp,
                        color = Color(0x99F4F1FF)
                    )
                }
            }

            Spacer(Modifier.height(34.dp))

            Text(
                text = todo?.title?.ifBlank { "未命名事项" } ?: "闹钟提醒测试",
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 3
            )

            val detail = buildString {
                if (todo != null && todo.primaryTime > 0L) {
                    append(android.text.format.DateFormat.format("M月d日 HH:mm", todo.primaryTime))
                    if (todo.repeatRule != "none") append(" · 重复")
                }
                if (todo != null && todo.note.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append(todo.note)
                }
            }
            if (detail.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = detail,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = Color(0xB3FFFFFF),
                    textAlign = TextAlign.Center,
                    maxLines = 4
                )
            }

            Spacer(Modifier.height(56.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (test) {
                    RingButton(
                        text = "关闭",
                        filled = true,
                        modifier = Modifier.weight(1f),
                        onClick = onComplete
                    )
                } else {
                    RingButton(
                        text = "稍后 ${TaskReminderScheduler.SNOOZE_MINUTES} 分钟",
                        filled = false,
                        modifier = Modifier.weight(1f),
                        onClick = onSnooze
                    )
                    RingButton(
                        text = "完成",
                        filled = true,
                        modifier = Modifier.weight(1f),
                        onClick = onComplete
                    )
                }
            }
        }
    }
}

@Composable
private fun RingButton(
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = Color(0xFF7566E8)
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(if (filled) accent else Color.White.copy(alpha = 0.10f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (filled) Color.White else Color(0xFFD9D3FF)
        )
    }
}
