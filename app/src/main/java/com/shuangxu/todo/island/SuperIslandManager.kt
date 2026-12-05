package com.shuangxu.todo.island

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.shuangxu.todo.MainActivity
import com.shuangxu.todo.R
import com.shuangxu.todo.data.PreferencesRepository
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.data.TodoRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * HyperOS 超级岛 / 焦点通知接入。
 *
 * 官方接入方式：普通 Notification + extras 中的 `miui.focus.param` JSON。
 * - HyperOS 3：呈现岛摘要态 / 大岛 / 小岛
 * - HyperOS 2：自动降级为焦点通知（状态栏 / 通知中心 / 锁屏 / 息屏）
 * - 其他品牌或权限未开通：普通通知
 *
 * 注意：正式上岛需要在小米澎湃 OS 开发者平台开通服务、配置签名并通过场景审核，
 * 详见 README。本实现在权限未开通时会自动降级，不影响应用本身。
 */
object SuperIslandManager {

    const val CHANNEL_ID = "shuangxu_island"
    private const val NOTIFICATION_ID = 20261

    const val ACTION_TOGGLE = "com.shuangxu.todo.ISLAND_TOGGLE"
    const val ACTION_ADD = "com.shuangxu.todo.ISLAND_ADD"
    const val ACTION_OPEN = "com.shuangxu.todo.ISLAND_OPEN"
    const val EXTRA_TODO_ID = "todo_id"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "霜序 · 超级岛",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "今日待办提醒"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    /** HyperOS 焦点通知协议版本：0=无 1=OS1 2=OS2 3=OS3(支持岛) */
    private fun focusProtocolVersion(context: Context): Int = try {
        Settings.System.getInt(context.contentResolver, "notification_focus_protocol", 0)
    } catch (e: Exception) {
        0
    }

    /** 系统属性反射判断是否具备岛能力 */
    private fun supportIsland(): Boolean = try {
        val clazz = Class.forName("android.os.SystemProperties")
        val get = clazz.getMethod("get", String::class.java, String::class.java)
        val value = get.invoke(null, "persist.sys.feature.island", "false") as? String
        value == "true" || value == "1"
    } catch (e: Exception) {
        false
    }

    /** 应用是否拥有焦点通知权限（content provider 查询，耗时，勿放 UI 线程） */
    private fun hasFocusPermission(context: Context): Boolean = try {
        val uri = Uri.parse("content://miui.statusbar.notification.public")
        val extras = Bundle().apply { putString("package", context.packageName) }
        val result = context.contentResolver.call(uri, "canShowFocus", null, extras)
        result?.getBoolean("canShowFocus", false) ?: false
    } catch (e: Exception) {
        false
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * 上一次发出的通知内容摘要。内容没变就不再 notify 一次——
     * 每次勾选都重发通知既费电，也会让岛/通知栏闪一下。
     */
    private var lastSignature: String? = null

    /** 根据待办内容同步（创建/更新）岛通知 */
    fun sync(context: Context) {
        val prefs = PreferencesRepository.get(context).prefs.value
        if (!prefs.islandEnabled || !hasNotificationPermission(context)) {
            dismiss(context)
            return
        }

        val pending = TodoRepository.get(context).todos.value
            .filter { !it.done }
            .sortedWith(
                compareByDescending<Todo> { it.pinned }
                    .thenBy { it.primaryTime == 0L }
                    .thenBy { it.primaryTime }
            )

        if (pending.isEmpty()) {
            dismiss(context)
            return
        }

        val signature = pending.joinToString("|") { "${it.id}:${it.title}:${it.primaryTime}" }
        if (signature == lastSignature) return
        lastSignature = signature

        val version = focusProtocolVersion(context)
        val withIsland = version >= 3 || supportIsland()
        val first = pending.first()

        val extras = Bundle().apply {
            putString("miui.focus.param", buildParam(pending, withIsland))

            val actions = Bundle()
            actions.putParcelable(
                "miui.focus.action_1",
                action(
                    context,
                    requestCode = 1,
                    action = ACTION_TOGGLE,
                    label = "完成",
                    iconRes = R.drawable.ic_widget_checked,
                    todoId = first.id
                )
            )
            actions.putParcelable(
                "miui.focus.action_2",
                action(
                    context,
                    requestCode = 2,
                    action = ACTION_ADD,
                    label = "添加",
                    iconRes = R.drawable.ic_widget_add
                )
            )
            putBundle("miui.focus.actions", actions)

            val pics = Bundle()
            pics.putParcelable(
                "miui.focus.pic_ticker",
                Icon.createWithResource(context, R.drawable.ic_stat_island)
            )
            putBundle("miui.focus.pics", pics)
        }

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle("霜序 · ${pending.size} 项待办")
            .setContentText(first.title)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent(context))
            .addExtras(extras)

        try {
            context.getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, builder.build())
        } catch (e: Exception) {
            // 某些设备在没有焦点通知权限时会拒绝扩展参数，退化为普通通知
            val fallback = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_island)
                .setContentTitle("霜序 · ${pending.size} 项待办")
                .setContentText(first.title)
                .setContentIntent(openIntent(context))
                .build()
            context.getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, fallback)
        }
    }

    private fun action(
        context: Context,
        requestCode: Int,
        action: String,
        label: String,
        iconRes: Int,
        todoId: String? = null
    ): Notification.Action {
        val intent = Intent(action).setPackage(context.packageName).apply {
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            if (todoId != null) putExtra(EXTRA_TODO_ID, todoId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Action.Builder(Icon.createWithResource(context, iconRes), label, pi).build()
    }

    private fun openIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            action = ACTION_OPEN
        }
        return PendingIntent.getActivity(
            context,
            3,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** 构建 miui.focus.param 协议体 */
    private fun buildParam(pending: List<Todo>, withIsland: Boolean): String {
        val first = pending.first()
        val second = pending.getOrNull(1)

        val paramV2 = JSONObject().apply {
            put("protocol", 1)
            put("business", "todo")
            put("enableFloat", true)
            put("islandFirstFloat", false)
            put("updatable", true)
            put("timeout", 60)
            put("filterWhenNoPermission", false)
            put("ticker", "霜序 · ${pending.size} 项待办")
            put("tickerPic", "miui.focus.pic_ticker")
            put("aodTitle", first.title)
            put("aodPic", "miui.focus.pic_ticker")

            put("baseInfo", JSONObject().apply {
                put("title", "今日待办 ${pending.size} 项")
                put("content", first.title + if (second != null) " 等" else "")
                put("colorTitle", "#7566E8")
                put("type", 2)
            })
            put("hintInfo", JSONObject().apply {
                put("type", 1)
                put("title", "完成")
                put("actionInfo", JSONObject().put("action", "miui.focus.action_1"))
            })
            put("actions", JSONArray()
                .put(JSONObject().put("action", "miui.focus.action_1"))
                .put(JSONObject().put("action", "miui.focus.action_2")))

            put("param_island", JSONObject().apply {
                put("islandProperty", 1)
                put("islandTimeout", 3600)
                if (withIsland) {
                    put("bigIslandArea", JSONObject().apply {
                        put("imageTextInfoLeft", JSONObject().apply {
                            put("type", 1)
                            put("picInfo", JSONObject()
                                .put("type", 1)
                                .put("pic", "miui.focus.pic_ticker"))
                            put("textInfo", JSONObject()
                                .put("frontTitle", "待办")
                                .put("title", "${pending.size} 项")
                                .put("content", first.title)
                                .put("useHighLight", false))
                        })
                    })
                    put("smallIslandArea", JSONObject().apply {
                        put("picInfo", JSONObject()
                            .put("type", 1)
                            .put("pic", "miui.focus.pic_ticker"))
                    })
                } else {
                    // OS2 只支持焦点通知，岛区域留空即可
                    put("bigIslandArea", JSONObject())
                    put("smallIslandArea", JSONObject())
                }
            })
        }

        return JSONObject().put("param_v2", paramV2).toString()
    }

    fun dismiss(context: Context) {
        // 通知已经被撤掉，签名也要一起清空：否则下次内容碰巧没变时会被去重逻辑跳过，
        // 通知就再也回不来了
        lastSignature = null
        try {
            context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        } catch (e: Exception) {
            // 忽略
        }
    }

    /** 便于设置页显示当前设备能力 */
    fun describeSupport(context: Context): String {
        val version = focusProtocolVersion(context)
        val island = supportIsland()
        val permission = hasFocusPermission(context)
        return when {
            version >= 3 || island -> if (permission) "HyperOS 3 超级岛已就绪" else "HyperOS 3 · 待开通焦点通知权限"
            version == 2 -> "HyperOS 2 焦点通知"
            else -> "当前设备使用普通通知"
        }
    }
}
