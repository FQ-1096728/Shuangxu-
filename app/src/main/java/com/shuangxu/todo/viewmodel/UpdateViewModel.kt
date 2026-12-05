package com.shuangxu.todo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.update.UpdateChecker
import com.shuangxu.todo.update.UpdateInfo
import com.shuangxu.todo.update.UpdatePrefs
import com.shuangxu.todo.update.UpdateSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class UpdateUiState(
    val checking: Boolean = false,
    val info: UpdateInfo? = null,
    /** 本次结果来自哪个源 */
    val sourceLabel: String = "",
    val error: String? = null,
    /** 至少完成过一次检查，用来区分「还没查」和「已是最新」 */
    val checked: Boolean = false,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val downloaded: File? = null,
    val installBlocked: Boolean = false,
    val autoCheck: Boolean = true,
    val sourceIndex: Int = -1,
    val lastCheckAt: Long = 0L,
    val dismissedCode: Int = 0
) {
    val hasUpdate: Boolean get() = info?.hasUpdate == true

    /** 首页横幅：有新版、且没被「稍后」掉 */
    val showBanner: Boolean
        get() = hasUpdate && info?.versionCode != dismissedCode

    val sourceName: String
        get() = UpdateSource.fromIndex(sourceIndex)?.label ?: "自动选择"
}

/**
 * 更新流程的状态机：检查 → 发现新版 → 下载 → 拉起安装。
 *
 * 放在单独的 ViewModel 里，而不是塞进 MainViewModel：
 * 更新是「一次性、可取消、带进度」的流程，和待办数据的增删改不是一类东西，
 * 混在一起会让那个已经很大的 VM 再长一截。
 */
class UpdateViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = UpdatePrefs(app)
    private val _state = MutableStateFlow(
        UpdateUiState(
            autoCheck = prefs.autoCheck,
            sourceIndex = prefs.sourceIndex,
            lastCheckAt = prefs.lastCheckAt,
            dismissedCode = prefs.dismissedCode
        )
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    val currentVersion: String = BuildConfig.VERSION_NAME
    val currentVersionCode: Int = BuildConfig.VERSION_CODE
    val repo: String = BuildConfig.UPDATE_REPO

    init {
        // 每次启动自动检查：只查清单（几十 KB），不下载，失败也完全静默
        if (prefs.autoCheck) check(manual = false)
    }

    fun check(manual: Boolean) {
        if (_state.value.checking || _state.value.downloading) return
        checkJob?.cancel()
        _state.value = _state.value.copy(
            checking = true,
            error = null,
            // 手动检查时清掉上一次的「稍后」，让横幅可以重新出现
            dismissedCode = if (manual) 0 else _state.value.dismissedCode
        )
        checkJob = viewModelScope.launch {
            val result = UpdateChecker.check(prefs.sourcesInOrder())
            val now = System.currentTimeMillis()
            prefs.lastCheckAt = now
            _state.value = _state.value.copy(
                checking = false,
                checked = true,
                info = result.info,
                sourceLabel = result.source?.label.orEmpty(),
                error = result.error,
                lastCheckAt = now,
                // 查到新版就不再拦截横幅
                dismissedCode = if (result.info?.hasUpdate == true) 0 else _state.value.dismissedCode
            )
            if (manual) {
                // 手动检查时如果源都连不上，把「走了哪些源」写进日志，便于排查
                result.error?.let {
                    com.shuangxu.todo.util.AppLog.w(
                        "Update",
                        "手动检查失败，已尝试 ${prefs.sourcesInOrder().joinToString { s -> s.label }}：$it"
                    )
                }
            }
        }
    }

    fun download() {
        val info = _state.value.info?.takeIf { it.hasUpdate } ?: return
        if (_state.value.downloading) return
        downloadJob?.cancel()
        _state.value = _state.value.copy(
            downloading = true,
            progress = 0f,
            downloaded = null,
            error = null,
            installBlocked = false
        )
        downloadJob = viewModelScope.launch {
            try {
                val file = UpdateChecker.download(
                    context = getApplication(),
                    info = info,
                    sources = prefs.sourcesInOrder(),
                    onProgress = { p -> _state.value = _state.value.copy(progress = p) }
                )
                _state.value = _state.value.copy(downloading = false, progress = 1f, downloaded = file)
                installNow(file)
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _state.value = _state.value.copy(
                    downloading = false,
                    progress = 0f,
                    error = "下载失败：${t.message ?: "网络异常"}"
                )
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        _state.value = _state.value.copy(downloading = false, progress = 0f)
    }

    /** 已下载过的包直接再次拉起安装器 */
    fun installAgain() {
        _state.value.downloaded?.let { installNow(it) } ?: download()
    }

    private fun installNow(file: File) {
        val started = UpdateChecker.install(getApplication(), file)
        _state.value = _state.value.copy(installBlocked = !started)
    }

    /** 从 About 页跳完「安装未知应用」授权页回来时调用 */
    fun reinstallIfReady() {
        val file = _state.value.downloaded ?: return
        if (UpdateChecker.canInstall(getApplication())) installNow(file)
    }

    fun setAutoCheck(enabled: Boolean) {
        prefs.autoCheck = enabled
        _state.value = _state.value.copy(autoCheck = enabled)
    }

    /** 换源按 自动 → 直连 → jsDelivr → gh-proxy → ghfast → 自动 轮转 */
    fun cycleSource() {
        val next = when (val cur = _state.value.sourceIndex) {
            -1 -> 0
            UpdateSource.entries.lastIndex -> -1
            else -> cur + 1
        }
        prefs.sourceIndex = next
        _state.value = _state.value.copy(sourceIndex = next, error = null)
        check(manual = true)
    }

    fun dismissBanner() {
        val code = _state.value.info?.versionCode ?: return
        prefs.dismissedCode = code
        _state.value = _state.value.copy(dismissedCode = code)
    }
}
