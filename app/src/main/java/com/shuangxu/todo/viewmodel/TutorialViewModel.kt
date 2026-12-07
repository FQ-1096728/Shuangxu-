package com.shuangxu.todo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.data.NoteRepository
import com.shuangxu.todo.data.PreferencesRepository
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.data.Tutorial
import com.shuangxu.todo.data.TutorialStep
import com.shuangxu.todo.util.AppLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 新手导览的状态机。
 *
 * 核心是「学到哪儿」这一个数：[PreferencesRepository.setTutorialSeenCode]。
 * 展示时把 `since > 已学版本` 的条目筛出来，于是：
 * - 全新安装（无历史数据）→ 看到全部基础功能；
 * - 老用户升级 → 只看到这一版新增的那几条；
 * - 从设置页主动重看 → 全部展示，且不改写已学记录。
 */
class TutorialViewModel(app: Application) : AndroidViewModel(app) {

    private val prefRepo = PreferencesRepository.get(app)
    private val currentCode = BuildConfig.VERSION_CODE

    private val _steps = MutableStateFlow<List<TutorialStep>>(emptyList())
    val steps: StateFlow<List<TutorialStep>> = _steps.asStateFlow()

    private val _visible = MutableStateFlow(false)
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    /** 本次是「主动重看」还是「升级/首次自动展示」；决定结束时要不要更新已学版本 */
    private var forced = false

    init {
        // 启动时自动判断：有新内容才出现，没有就一次都不打扰
        open(auto = true)
    }

    /** @param auto true = 只展示未学过的；false = 从设置页重看全部 */
    fun open(auto: Boolean) {
        val seen = effectiveSeen()
        val steps = if (auto) {
            Tutorial.pending(seen, currentCode)
        } else {
            Tutorial.STEPS.filter { it.since <= currentCode }
        }
        if (steps.isEmpty()) {
            AppLog.d("Tutorial", "没有待展示的导览（seen=$seen, current=$currentCode）")
            return
        }
        forced = !auto
        _steps.value = steps
        _visible.value = true
        AppLog.i(
            "Tutorial",
            "展示导览：${steps.size} 条（${if (auto) "新增" else "重看"}，seen=$seen, current=$currentCode）"
        )
    }

    fun finish() {
        if (!_visible.value) return
        if (!forced) prefRepo.setTutorialSeenCode(currentCode)
        _visible.value = false
    }

    /**
     * 已学版本。
     *
     * 教程是在 [Tutorial.BASELINE] 版引进的，老用户的数据里没有这个字段。
     * 此时用「有没有内容」区分：存过待办/笔记的是老用户，标记为已学基线，
     * 只补看之后新增的；一片空白才是真正的第一次使用，从头讲。
     */
    private fun effectiveSeen(): Int {
        prefRepo.prefs.value.tutorialSeenCode?.let { return it }
        val app = getApplication<Application>()
        val hasData = TodoRepository.get(app).todos.value.isNotEmpty() ||
            NoteRepository.get(app).notes.value.isNotEmpty()
        return if (hasData) Tutorial.BASELINE else 0
    }
}
