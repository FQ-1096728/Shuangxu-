package com.shuangxu.todo.update

import android.content.Context

/**
 * 更新相关的本地偏好。
 *
 * 单独一个 SharedPreferences，不往 PreferencesRepository 里塞：
 * 那边的对象是整份 JSON 序列化的，Gson 走 Unsafe 分配，加字段会让老数据的引用类型变 null，
 * 每次都得额外做一遍兼容。这几个开关不值得动那个数据结构。
 */
class UpdatePrefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("shuangxu_update", Context.MODE_PRIVATE)

    /** 每次启动自动检查 */
    var autoCheck: Boolean
        get() = sp.getBoolean(KEY_AUTO, true)
        set(value) = sp.edit().putBoolean(KEY_AUTO, value).apply()

    /** -1 = 自动（依次尝试），其余为 [UpdateSource] 的序号 */
    var sourceIndex: Int
        get() = sp.getInt(KEY_SOURCE, -1)
        set(value) = sp.edit().putInt(KEY_SOURCE, value).apply()

    var lastCheckAt: Long
        get() = sp.getLong(KEY_LAST_CHECK, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_CHECK, value).apply()

    /** 已经提示过、用户点了「稍后」的版本，首页横幅不再重复弹 */
    var dismissedCode: Int
        get() = sp.getInt(KEY_DISMISSED, 0)
        set(value) = sp.edit().putInt(KEY_DISMISSED, value).apply()

    /** 当前要用的源列表：自动模式按 [UpdateSource.AUTO_ORDER]，否则只试选中的那个 */
    fun sourcesInOrder(): List<UpdateSource> {
        val picked = UpdateSource.fromIndex(sourceIndex) ?: return UpdateSource.AUTO_ORDER
        return listOf(picked) + UpdateSource.AUTO_ORDER.filter { it != picked }
    }

    private companion object {
        const val KEY_AUTO = "auto_check"
        const val KEY_SOURCE = "source_index"
        const val KEY_LAST_CHECK = "last_check_at"
        const val KEY_DISMISSED = "dismissed_code"
    }
}
