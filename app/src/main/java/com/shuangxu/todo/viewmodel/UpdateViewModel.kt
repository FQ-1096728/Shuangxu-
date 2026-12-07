package com.shuangxu.todo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.update.UpdateChecker
import com.shuangxu.todo.update.UpdateInfo
import com.shuangxu.todo.update.UpdatePrefs
import com.shuangxu.todo.update.UpdateSource
import com.shuangxu.todo.util.AppLog
import com.shuangxu.todo.util.dayKey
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
    /** 每条失败线路的具体原因（换源排查用） */
    val errorDetail: String? = null,
    /** 清单不存在（404）：与网络不通分开提示，避免误导用户去换源 */
    val manifestMissing: Boolean = false,
    /** 至少完成过一次检查，用来区分「还没查」和「已是最新」 */
    val checked: Boolean = false,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val downloaded: File? = null,
    val installBlocked: Boolean = false,
    val autoCheck: Boolean = true,
    /** 选中的源名字；[UpdateSource.AUTO_KEY] 表示自动 */
    val sourceKey: String = UpdateSource.AUTO_KEY,
    val lastCheckAt: Long = 0L,
    val dismissedCode: Int = 0,
    /** 更新弹窗是否正在展示 */
    val promptVisible: Boolean = false
) {
    val hasUpdate: Boolean get() = info?.hasUpdate == true

    /** 首页横幅：有新版、且没被「稍后」掉 */
    val showBanner: Boolean
        get() = hasUpdate && info?.versionCode != dismissedCode

    /** 弹窗：有新版时才显示，且用户没把它关掉/忽略掉 */
    val showPrompt: Boolean
        get() = promptVisible && hasUpdate

    /** 更新内容按条展示（清单里用「；」或换行分段） */
    val noteLines: List<String>
        get() = info?.notes.orEmpty()
            .split('\n', '；', ';')
            .map { it.trim().trimStart('-', '•', '*').trim() }
            .filter { it.isNotBlank() }
            .take(6)

    val selectedSource: UpdateSource? get() = UpdateSource.fromKey(sourceKey)

    val sourceName: String get() = selectedSource?.label ?: "自动选择"

    val sourceNote: String
        get() = selectedSource?.note ?: "并行尝试全部线路，取最快的一条"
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
            sourceKey = prefs.sourceKey,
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
        // 启动自动检查，但**有节流**：距上次检查不足 12 小时就跳过。
        // 以前每次冷启动都会让 9 条线路同时竞速，连不上时要空等几十秒，
        // 既是启动卡顿的一半来源，也是肉眼可见的耗电与流量。
        if (prefs.autoCheck) {
            val elapsed = System.currentTimeMillis() - prefs.lastCheckAt
            if (elapsed >= AUTO_CHECK_INTERVAL_MS) {
                check(manual = false)
            } else {
                AppLog.i("Update", "跳过自动检查：${elapsed / 60_000} 分钟前刚查过（节流 12 小时）")
            }
        }
    }

    fun check(manual: Boolean) {
        if (_state.value.checking || _state.value.downloading) return
        checkJob?.cancel()
        _state.value = _state.value.copy(
            checking = true,
            error = null,
            errorDetail = null,
            manifestMissing = false,
            // 手动检查时清掉上一次的「稍后」，让横幅可以重新出现
            dismissedCode = if (manual) 0 else _state.value.dismissedCode
        )
        checkJob = viewModelScope.launch {
            val picked = prefs.pickedSource()
            val sources = prefs.sourcesInOrder()
            // 自动检查和手动检查都要留痕：否则「自动检测没反应」时无从判断它到底跑没跑
            val tag = if (manual) "手动检查" else "自动检查"
            AppLog.i(
                "Update",
                "${tag}开始：${sources.size} 条线路（${picked?.label ?: "自动竞速"}）"
            )
            val startedAt = System.currentTimeMillis()
            val result = UpdateChecker.check(sources, preferFirst = picked != null)
            val elapsed = System.currentTimeMillis() - startedAt
            val now = System.currentTimeMillis()
            prefs.lastCheckAt = now
            _state.value = _state.value.copy(
                checking = false,
                checked = true,
                info = result.info,
                sourceLabel = result.source?.label.orEmpty(),
                error = result.error,
                manifestMissing = result.manifestMissing,
                // 只有整体失败才把逐条原因摆出来；成功时那几条失败属于「被跳过的支路」，不必吓人
                errorDetail = result.failures
                    .takeIf { result.error != null && it.isNotEmpty() }
                    ?.joinToString("\n"),
                lastCheckAt = now,
                // 查到新版就不再拦截横幅
                dismissedCode = if (result.info?.hasUpdate == true) 0 else _state.value.dismissedCode,
                // 自动检查到新版才弹窗；手动检查时用户就在关于页，不必再糊一层
                promptVisible = shouldPrompt(result.info, manual, now)
            )
            if (result.error != null) {
                // 失败时把「走了哪些源、各自为什么失败、总共耗时」一次写全，排查时不用来回翻
                AppLog.w(
                    "Update",
                    "${tag}失败（${elapsed}ms），已尝试 ${sources.joinToString { s -> s.label }}：" +
                        "${result.error}；清单地址 ${UpdateChecker.manifestProbeUrl}"
                )
            } else {
                AppLog.i(
                    "Update",
                    "${tag}成功（${elapsed}ms）：${result.source?.label} · " +
                        "${result.info?.versionName}（code ${result.info?.versionCode}）"
                )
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

    /** 选定一条源（null = 自动），随即重查一次，让用户马上看到这条线路通不通 */
    fun selectSource(source: UpdateSource?) {
        val key = source?.name ?: UpdateSource.AUTO_KEY
        prefs.sourceKey = key
        _state.value = _state.value.copy(sourceKey = key, error = null, errorDetail = null)
        check(manual = true)
    }

    fun dismissBanner() {
        val code = _state.value.info?.versionCode ?: return
        prefs.dismissedCode = code
        _state.value = _state.value.copy(dismissedCode = code)
    }

    // ------------------------------------------------------------ 更新弹窗

    /**
     * 自动检查到新版时是否该弹窗。
     *
     * 三道闸门：手动检查不弹（人已经在关于页看到全部信息）、「忽略此版本」永久有效、
     * 「今日不再提示」只压当天。
     */
    private fun shouldPrompt(info: UpdateInfo?, manual: Boolean, now: Long): Boolean {
        if (info?.hasUpdate != true) return false
        if (manual) return false
        if (prefs.ignoredCode == info.versionCode) return false
        if (prefs.promptSuppressedDay == dayKey(now)) return false
        return true
    }

    /** 右上角关闭：只收本次，横幅还在，下次启动或手动检查仍可再提醒 */
    fun dismissPrompt() {
        _state.value = _state.value.copy(promptVisible = false)
    }

    /** 今日不再提示：记下当天日期，今天内不再自动弹（手动点横幅仍可打开） */
    fun suppressPromptToday() {
        prefs.promptSuppressedDay = dayKey(System.currentTimeMillis())
        _state.value = _state.value.copy(promptVisible = false)
        AppLog.i("Update", "更新弹窗：今日不再提示")
    }

    /** 忽略此版本：弹窗与横幅一起收掉，直到出现更高的版本号 */
    fun ignoreVersion() {
        val code = _state.value.info?.versionCode ?: return
        prefs.ignoredCode = code
        prefs.dismissedCode = code
        _state.value = _state.value.copy(promptVisible = false, dismissedCode = code)
        AppLog.i("Update", "更新弹窗：忽略版本 $code")
    }

    /** 点首页横幅 → 重新打开弹窗（不受「今日不再提示」限制，这是用户主动要的） */
    fun openPrompt() {
        if (_state.value.hasUpdate) {
            _state.value = _state.value.copy(promptVisible = true)
        }
    }

    private companion object {
        /** 自动检查的最小间隔：启动频繁也不会反复联网 */
        const val AUTO_CHECK_INTERVAL_MS = 12L * 60 * 60 * 1000
    }
}
