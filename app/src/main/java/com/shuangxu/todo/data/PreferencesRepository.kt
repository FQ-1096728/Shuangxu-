package com.shuangxu.todo.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shuangxu.todo.widget.WidgetRefresh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 导航栏页面标识 */
object Pages {
    const val TODAY = "today"
    const val ALL = "all"
    const val DONE = "done"
    const val CALENDAR = "calendar"

    val DEFAULT_ORDER = listOf(TODAY, ALL, DONE, CALENDAR)
}

/** 应用偏好设置。themeMode: 0=跟随系统 1=浅色 2=深色 */
data class AppPrefs(
    val cornerRadius: Int = 22,
    val navOrder: List<String> = Pages.DEFAULT_ORDER,
    val islandEnabled: Boolean = true,
    val widgetShowDone: Boolean = false,
    val hapticFeedback: Boolean = true,
    val themeMode: Int = 0,
    val customTags: List<String> = emptyList(),
    /** 运行日志保留天数，0 表示不按日期清理 */
    val logRetentionDays: Int = 14,
    /**
     * 调试级日志是否落盘。用可空类型是因为 Gson 走 Unsafe 分配，
     * 老数据里没有这个键时读到的是 null，正好等于「关闭」。
     */
    val logVerbose: Boolean? = null,
    /**
     * 已经学到哪个 versionCode 的全部导览内容。
     * null / 0 表示从未学过（全新安装，展示全部基础功能）；
     * 老用户首次升级到含导览的版本时会被初始化成 [Tutorial.BASELINE]。
     */
    val tutorialSeenCode: Int? = null,
    /**
     * 今日页排序方式：0=智能（时间优先）1=优先级优先 2=按优先级分组。
     * 可空是为了兼容旧数据 —— Gson 走 Unsafe，缺字段时读到 null，正好等于「智能」。
     */
    val todaySortMode: Int? = null,
    /**
     * 卡片阴影强度（0.6–1.6，默认 1）。
     * 可空同样为了兼容旧数据：Gson 缺字段时读到 null，归一化为 1。
     */
    val glassScale: Float? = null,
    /**
     * 柔光玻璃开关。默认关闭（Nexio 纯色扁平），
     * 可空为了兼容旧数据：Gson 缺字段读到 null，归一化 false。
     */
    val glassEnabled: Boolean? = null
) {
    /** 归一化后的排序方式，越界值一律当智能排序 */
    val todaySort: Int get() = (todaySortMode ?: 0).coerceIn(0, 2)

    /** 归一化后的卡片阴影强度：缺失 / 越界都收进 0.6–1.6 */
    val glassScaleValue: Float get() = (glassScale ?: 1f).coerceIn(0.6f, 1.6f)

    /** 归一化后的柔光玻璃开关：旧数据缺失即关闭 */
    val glassEnabledValue: Boolean get() = glassEnabled == true
}

class PreferencesRepository private constructor(private val context: Context) {

    private val sharedPrefs = context.getSharedPreferences("shuangxu_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _prefs = MutableStateFlow(load())
    val prefs: StateFlow<AppPrefs> = _prefs.asStateFlow()

    private fun load(): AppPrefs = try {
        val json = sharedPrefs.getString(KEY_DATA, null)
        if (json.isNullOrBlank()) AppPrefs()
        else {
            val loaded = gson.fromJson<AppPrefs>(json, object : TypeToken<AppPrefs>() {}.type) ?: AppPrefs()
            // 兼容旧版本里缺失或重复的页面顺序
            val order = loaded.navOrder.distinct().filter { it in Pages.DEFAULT_ORDER }
            loaded.copy(navOrder = if (order.size == Pages.DEFAULT_ORDER.size) order else Pages.DEFAULT_ORDER)
        }
    } catch (e: Exception) {
        AppPrefs()
    }

    private fun save(next: AppPrefs) {
        _prefs.value = next
        sharedPrefs.edit().putString(KEY_DATA, gson.toJson(next)).apply()
        WidgetRefresh.request(context)
    }

    fun setCornerRadius(value: Int) {
        save(_prefs.value.copy(cornerRadius = value.coerceIn(4, 40)))
    }

    /** 拖动导航栏后保存新的页面顺序 */
    fun setNavOrder(order: List<String>) {
        if (order.size != Pages.DEFAULT_ORDER.size) return
        save(_prefs.value.copy(navOrder = order))
    }

    fun setIslandEnabled(enabled: Boolean) {
        save(_prefs.value.copy(islandEnabled = enabled))
    }

    fun setWidgetShowDone(show: Boolean) {
        save(_prefs.value.copy(widgetShowDone = show))
    }

    fun setHapticFeedback(enabled: Boolean) {
        save(_prefs.value.copy(hapticFeedback = enabled))
    }

    fun setThemeMode(mode: Int) {
        save(_prefs.value.copy(themeMode = mode.coerceIn(0, 2)))
    }

    fun setLogRetentionDays(days: Int) {
        save(_prefs.value.copy(logRetentionDays = days.coerceIn(0, 365)))
        com.shuangxu.todo.util.AppLog.setRetentionDays(days)
    }

    /** 详细日志：只在排查问题时打开，平时关着省电 */
    fun setLogVerbose(enabled: Boolean) {
        save(_prefs.value.copy(logVerbose = enabled))
        com.shuangxu.todo.util.AppLog.setVerbose(enabled)
    }

    /** 记录「导览已学到哪个版本」；传当前 versionCode 即表示全部看完 */
    fun setTutorialSeenCode(code: Int) {
        save(_prefs.value.copy(tutorialSeenCode = code))
    }

    /** 切换今日页排序方式：0=智能 1=优先级优先 2=按优先级分组 */
    fun setTodaySortMode(mode: Int) {
        save(_prefs.value.copy(todaySortMode = mode.coerceIn(0, 2)))
    }

    /** 卡片阴影强度：0.6–1.6，只改投影深度与描边浓度，不改布局 */
    fun setGlassScale(value: Float) {
        save(_prefs.value.copy(glassScale = value.coerceIn(0.6f, 1.6f)))
    }

    /** 柔光玻璃开关：开启后卡片与导航变为半透明玻璃，默认关闭保持 Nexio 扁平 */
    fun setGlassEnabled(enabled: Boolean) {
        save(_prefs.value.copy(glassEnabled = enabled))
    }

    fun addCustomTag(tag: String) {
        val value = tag.trim().take(12)
        if (value.isBlank() || value in _prefs.value.customTags) return
        save(_prefs.value.copy(customTags = _prefs.value.customTags + value))
    }

    companion object {
        private const val KEY_DATA = "data"

        @Volatile
        private var instance: PreferencesRepository? = null

        fun get(context: Context): PreferencesRepository = instance ?: synchronized(this) {
            instance ?: PreferencesRepository(context.applicationContext).also { instance = it }
        }
    }
}
