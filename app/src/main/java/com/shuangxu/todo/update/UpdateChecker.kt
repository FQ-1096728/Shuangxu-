package com.shuangxu.todo.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.Channel
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/** 远程版本清单（仓库根目录 version.json） */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val publishedAt: String,
    /** 低于此 versionCode 的版本被强制提示（可选，缺省 0 表示不强制） */
    val minVersionCode: Int
) {
    val hasUpdate: Boolean get() = versionCode > BuildConfig.VERSION_CODE
    val forced: Boolean get() = minVersionCode > BuildConfig.VERSION_CODE
}

data class CheckResult(
    val info: UpdateInfo? = null,
    val source: UpdateSource? = null,
    val error: String? = null,
    /** 每条失败线路的具体原因，换源排查时用 */
    val failures: List<String> = emptyList(),
    /** 清单本身不存在（404），而不是网络不通——两者的处理建议完全不同 */
    val manifestMissing: Boolean = false
)

/**
 * 清单文件确实不存在（HTTP 404）。
 *
 * 与「连不上」分开，是因为排查方向完全不同：连不上要换源，404 换多少源都没用，
 * 只有「仓库没公开」或「version.json 没推上去」两种可能。
 */
class ManifestMissingException : IllegalStateException("HTTP 404")

/**
 * 版本清单的拉取、APK 下载与安装拉起。
 *
 * 全部用 HttpURLConnection：只发两个 GET，没有必要为此引入 OkHttp。
 *
 * 换源策略分两种：
 * - 用户指定了源：先单独试它（一条线路，通常 1~2 秒出结果），成功了就不惊动别的线路；
 * - 自动模式 / 指定源失败后：**并行竞速**，谁先返回用谁。
 *
 * 并行而不是串行，是因为国内能用的线路有近十条，而每条在不通时都要等到超时——
 * 串行试一遍要一分钟，用户只会以为「检查更新卡死了」。
 */
object UpdateChecker {

    private const val UA = "Shuangxu-Android-Updater"
    private const val CONNECT_TIMEOUT = 6_000
    private const val READ_TIMEOUT = 12_000

    /** CDN 先给了清单后，再多等这么久看看直连线路有没有更新的一份 */
    private const val FRESH_GRACE_MS = 1_500L

    /** 仓库没公开或清单没推上去时统一用这条文案，UI 再补一句可操作的提示 */
    const val MISSING_MANIFEST_ERROR = "版本清单不存在（HTTP 404）"

    /** 排查时最该先点开的地址：raw 上的清单，404 一眼可见 */
    val manifestProbeUrl: String get() = UpdateSource.GITHUB.manifestUrl(withNonce = false)

    /**
     * @param preferFirst 是否先单独试第一条（用户手动指定的源）。自动模式下应传 false，直接竞速。
     */
    suspend fun check(
        sources: List<UpdateSource>,
        preferFirst: Boolean = false
    ): CheckResult = withContext(Dispatchers.IO) {
        if (sources.isEmpty()) return@withContext CheckResult(error = "没有可用的更新源")

        if (preferFirst && sources.size > 1) {
            val head = sources.first()
            val outcome = runCatching { fetchManifest(head) }
            outcome.getOrNull()?.let { info ->
                AppLog.i("Update", "清单拉取成功：${head.label} · ${info.versionName}")
                return@withContext CheckResult(info = info, source = head)
            }
            val reason = outcome.exceptionOrNull()?.message ?: "未知错误"
            AppLog.w("Update", "清单拉取失败：${head.label} · $reason")
            val rest = race(sources.drop(1))
            return@withContext if (rest.info != null) rest
            else rest.copy(failures = listOf("${head.label}：$reason") + rest.failures)
        }
        return@withContext race(sources)
    }

    /** 同时向所有线路要清单，第一份成功的就留下，其余立刻取消 */
    private suspend fun race(sources: List<UpdateSource>): CheckResult = coroutineScope {
        if (sources.isEmpty()) return@coroutineScope CheckResult(error = "没有可用的更新源")

        val channel = Channel<Pair<UpdateSource, Result<UpdateInfo>>>(Channel.UNLIMITED)
        val jobs = sources.map { source ->
            launch {
                val outcome = runCatching { fetchManifest(source) }
                channel.send(source to outcome)
            }
        }

        val failures = mutableListOf<String>()
        var missingCount = 0
        var authoritySaysMissing = false
        var found: CheckResult? = null
        for (i in sources.indices) {
            // CDN 有小时级缓存，先命中它时再等一会儿其它线路：不然会拿着昨天的清单
            // 告诉用户「已是最新」，刚发的版本得等缓存过期才被看见。
            val viaCdn = found != null && found?.source?.canDownload == false
            val next = when {
                found == null -> channel.receive()
                viaCdn -> withTimeoutOrNull(FRESH_GRACE_MS) { channel.receive() }
                else -> null
            } ?: break
            val (source, outcome) = next
            val info = outcome.getOrNull()
            if (info != null) {
                AppLog.i("Update", "清单拉取成功：${source.label} · ${info.versionName}")
                val known = found?.info
                if (known != null && known.versionCode >= info.versionCode) {
                    // 同一版或更旧：保留已知最新的一份，忽略这条（多为 CDN 缓存滞后）
                    AppLog.d("Update", "忽略较旧的清单：${source.label} · ${info.versionName}")
                } else {
                    found = CheckResult(info = info, source = source)
                }
            } else {
                val error = outcome.exceptionOrNull()
                val reason = error?.message ?: "未知错误"
                AppLog.w("Update", "清单拉取失败：${source.label} · $reason")
                failures += "${source.label}：$reason"
                if (error is ManifestMissingException) {
                    missingCount++
                    // 官方 raw 说没有，那就是真没有：再等别的线路超时只是白让用户等
                    if (source.isAuthority) authoritySaysMissing = true
                }
            }
            // 拿到的是直连/加速线路的清单（不受缓存影响），或已能确定「清单不存在」，就不必再等
            if (found?.source?.canDownload == true || authoritySaysMissing) break
        }

        jobs.forEach { it.cancel() }

        found?.let { return@coroutineScope it }

        // 所有线路都诚实地说 404，等于互相印证了同一件事
        val allSayMissing = failures.isNotEmpty() && missingCount == failures.size
        return@coroutineScope if (authoritySaysMissing || allSayMissing) {
            CheckResult(
                error = MISSING_MANIFEST_ERROR,
                failures = failures,
                manifestMissing = true
            )
        } else {
            CheckResult(error = "全部 ${sources.size} 条线路都失败", failures = failures)
        }
    }

    private fun fetchManifest(source: UpdateSource): UpdateInfo {
        val conn = (URL(source.manifestUrl()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT
            readTimeout = READ_TIMEOUT
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) throw ManifestMissingException()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val obj = JsonParser.parseString(text).asJsonObject
            val apk = obj.get("apk")?.asString.orEmpty()
            if (apk.isBlank()) throw IllegalStateException("清单缺少 apk 地址")
            return UpdateInfo(
                versionCode = obj.get("versionCode")?.asInt ?: 0,
                versionName = obj.get("versionName")?.asString.orEmpty(),
                notes = obj.get("notes")?.asString.orEmpty(),
                apkUrl = apk,
                sizeBytes = obj.get("size")?.asLong ?: 0L,
                sha256 = obj.get("sha256")?.asString.orEmpty(),
                publishedAt = obj.get("publishedAt")?.asString.orEmpty(),
                minVersionCode = obj.get("minVersionCode")?.asInt ?: 0
            )
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 下载 APK 到 cacheDir/updates。
     *
     * 与 check 一样按顺序换源；下载完校验 sha256（清单里有才校验），
     * 校验不过就删掉重来下一个源——半截文件和被篡改的包都不会被交给安装器。
     */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        sources: List<UpdateSource>,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // 清掉上一版遗留的安装包，避免缓存无限增长
        dir.listFiles()?.forEach { if (it.name != fileNameOf(info)) it.delete() }

        // CDN 只镜像仓库文件，不托管 Release 资产，下载时直接跳过
        val usable = sources.filter { it.canDownload }.ifEmpty { sources }

        var lastError: Throwable? = null
        for (source in usable) {
            val target = File(dir, fileNameOf(info))
            try {
                if (target.exists() && target.length() == info.sizeBytes && info.sizeBytes > 0L) {
                    onProgress(1f)
                    return@withContext target
                }
                target.delete()
                downloadFrom(source.downloadUrl(info.apkUrl), target, info.sizeBytes, onProgress)
                if (info.sha256.isNotBlank()) {
                    val actual = sha256Of(target)
                    if (!actual.equals(info.sha256, ignoreCase = true)) {
                        target.delete()
                        throw IllegalStateException("校验失败（sha256 不一致）")
                    }
                }
                AppLog.i("Update", "下载完成：${source.label} · ${target.length()} 字节")
                onProgress(1f)
                return@withContext target
            } catch (t: Throwable) {
                lastError = t
                AppLog.w("Update", "下载失败：${source.label} · ${t.message}")
                runCatching { target.delete() }
                coroutineContext.ensureActive()
            }
        }
        throw lastError ?: IllegalStateException("所有下载源均失败")
    }

    private suspend fun downloadFrom(url: String, target: File, expected: Long, onProgress: (Float) -> Unit) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT
            readTimeout = READ_TIMEOUT
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: expected
            var written = 0L
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    var lastTick = 0f
                    while (input.read(buffer).also { read = it } > 0) {
                        coroutineContext.ensureActive()
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0L) {
                            val p = (written.toFloat() / total).coerceIn(0f, 0.99f)
                            // 每 1% 才回调一次，避免高频刷新拖慢 UI
                            if (p - lastTick > 0.01f || written == total) {
                                lastTick = p
                                onProgress(p)
                            }
                        }
                    }
                }
            }
            if (total > 0L && written != total) {
                throw IllegalStateException("下载不完整（$written/$total）")
            }
        } finally {
            conn.disconnect()
        }
    }

    fun fileNameOf(info: UpdateInfo): String = "shuangxu-${info.versionName}.apk"

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            var read: Int
            while (input.read(buffer).also { read = it } > 0) digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    // ---------------------------------------------------------------- 安装

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** 系统里「安装未知应用」没给权限时，跳到对应的开关页 */
    fun openInstallPermission(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                    .setData(Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            AppLog.w("Update", "无法打开安装权限页：${it.message}")
        }
    }

    /**
     * 拉起系统安装器。
     *
     * @return false 表示被「安装未知应用」权限拦住，已跳转到授权页
     */
    fun install(context: Context, file: File): Boolean {
        if (!canInstall(context)) {
            openInstallPermission(context)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }
            .onFailure { AppLog.w("Update", "拉起安装器失败：${it.message}") }
            .isSuccess
    }
}
