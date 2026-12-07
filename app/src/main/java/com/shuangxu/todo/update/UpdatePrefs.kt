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

    /**
     * 选中的源，存**名字**（[UpdateSource.name]）而不是序号。
     *
     * 早先存的是下标，后来给源加了几条线路，下标立刻就对不上了——
     * 用户存着 2 号，列表一变就变成另一条线路。存名字是唯一不会随列表变化而错位的方式。
     */
    var sourceKey: String
        get() {
            sp.getString(KEY_SOURCE_KEY, null)?.let { return it }
            // 老版本是 Int 下标，读一次并就地迁移（同一个键用不同类型读会抛 ClassCastException，所以换了新键名）
            val legacyIndex = sp.getInt(KEY_SOURCE_LEGACY, -1)
            val migrated = UpdateSource.LEGACY_BY_INDEX.getOrNull(legacyIndex) ?: UpdateSource.AUTO_KEY
            sp.edit().putString(KEY_SOURCE_KEY, migrated).remove(KEY_SOURCE_LEGACY).apply()
            return migrated
        }
        set(value) = sp.edit().putString(KEY_SOURCE_KEY, value).apply()

    var lastCheckAt: Long
        get() = sp.getLong(KEY_LAST_CHECK, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_CHECK, value).apply()

    /** 已经提示过、用户点了「稍后」的版本，首页横幅不再重复弹 */
    var dismissedCode: Int
        get() = sp.getInt(KEY_DISMISSED, 0)
        set(value) = sp.edit().putInt(KEY_DISMISSED, value).apply()

    /**
     * 用户在更新弹窗上选了「今日不再提示」的日期（yyyy-MM-dd）。
     * 只压到今天为止：明天启动、或手动检查，都还是可以再提醒一次。
     */
    var promptSuppressedDay: String
        get() = sp.getString(KEY_PROMPT_DAY, "").orEmpty()
        set(value) = sp.edit().putString(KEY_PROMPT_DAY, value).apply()

    /**
     * 用户点了「忽略此版本」。
     *
     * 与 [dismissedCode] 的区别：那个是横幅上的「稍后」，每次检查到新版都会被清零重来；
     * 这个是弹窗上的「忽略」，必须一直有效，否则下次检查又弹，等于没选项。
     */
    var ignoredCode: Int
        get() = sp.getInt(KEY_IGNORED, 0)
        set(value) = sp.edit().putInt(KEY_IGNORED, value).apply()

    /** 用户手动指定的源；null 表示「自动」 */
    fun pickedSource(): UpdateSource? = UpdateSource.fromKey(sourceKey)

    /** 指定了源就把它排到最前，其余线路作为兜底；自动模式按 [UpdateSource.AUTO_ORDER] */
    fun sourcesInOrder(): List<UpdateSource> {
        val picked = pickedSource() ?: return UpdateSource.AUTO_ORDER
        return listOf(picked) + UpdateSource.AUTO_ORDER.filter { it != picked }
    }

    private companion object {
        const val KEY_AUTO = "auto_check"
        const val KEY_SOURCE_KEY = "source_key"
        const val KEY_SOURCE_LEGACY = "source_index"
        const val KEY_LAST_CHECK = "last_check_at"
        const val KEY_DISMISSED = "dismissed_code"
        const val KEY_PROMPT_DAY = "prompt_suppressed_day"
        const val KEY_IGNORED = "ignored_code"
    }
}
