package com.shuangxu.todo.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.util.AppLog

/**
 * 小组件上的交互统一从这里走：勾选完成后立刻重算并推送，桌面与岛同步更新。
 * 单独放一个 Receiver 是为了让三种尺寸共用同一套点击逻辑，
 * 不必把 PendingIntent 分别指向各自的 Provider。
 */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        handle(context, intent)
    }

    companion object {
        fun handle(context: Context, intent: Intent) {
            val app = context.applicationContext
            when (intent.action) {
                WidgetDataHelper.ACTION_TOGGLE -> {
                    val id = intent.getStringExtra(WidgetDataHelper.EXTRA_TODO_ID)
                    if (id.isNullOrBlank()) {
                        AppLog.w("Widget", "勾选事件缺少 todo id，已忽略")
                    } else {
                        AppLog.i("Widget", "小组件勾选 todo=$id")
                        TodoRepository.get(app).toggle(id)
                    }
                }
                else -> AppLog.w("Widget", "未知的小组件事件：${intent.action}")
            }
            WidgetRefresh.updateAll(app, "小组件操作")
        }
    }
}
