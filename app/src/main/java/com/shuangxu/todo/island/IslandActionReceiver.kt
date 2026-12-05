package com.shuangxu.todo.island

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.data.TodoRepository

/** 超级岛 / 通知上的交互按钮 */
class IslandActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SuperIslandManager.ACTION_TOGGLE -> {
                val id = intent.getStringExtra(SuperIslandManager.EXTRA_TODO_ID)
                if (!id.isNullOrBlank()) TodoRepository.get(context).toggle(id)
            }

            SuperIslandManager.ACTION_ADD,
            SuperIslandManager.ACTION_OPEN -> {
                val open = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("open_add", intent.action == SuperIslandManager.ACTION_ADD)
                }
                context.startActivity(open)
            }
        }
    }
}
