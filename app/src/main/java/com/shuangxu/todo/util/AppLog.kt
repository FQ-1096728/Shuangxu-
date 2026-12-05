package com.shuangxu.todo.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import com.shuangxu.todo.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/**
 * 应用运行日志。
 *
 * 设计要点：
 * - 按天分文件（log-yyyy-MM-dd.txt），便于按日期做保留期清理；
 * - 写盘放到单线程队列里，界面线程只写内存缓冲，不会因为 IO 卡顿；
 * - 内存里保留最近 [MAX_MEMORY_LINES] 行，导出时一并附上（即使文件写失败也能拿到现场）；
 * - 保留期 [setRetentionDays] 天以外的文件在启动 / 跨天 / 批量写入时自动删除，
 *   同时兜底一个总大小上限，防止极端情况下把用户空间写满。
 */
object AppLog {

    private const val LEVEL_DEBUG = 3
    private const val LEVEL_INFO = 4
    private const val LEVEL_WARN = 5
    private const val LEVEL_ERROR = 6

    private const val DIR_NAME = "logs"
    private const val MAX_MEMORY_LINES = 400
    /** 单个日志文件超过这个大小就归档成 .1/.2，避免单文件无限膨胀 */
    private const val MAX_ACTIVE_BYTES = 512L * 1024
    private const val MAX_ARCHIVES = 3
    /** 所有日志文件总大小上限（超过就从最旧的开始删） */
    private const val MAX_TOTAL_BYTES = 4L * 1024 * 1024
    /** 每写这么多行做一次体积检查 */
    private const val CHECK_EVERY_LINES = 200

    const val DEFAULT_RETENTION_DAYS = 14
    /** 0 表示不按日期清理，只受总大小约束 */
    val RETENTION_OPTIONS = listOf(7, 14, 30, 0)

    private val io = Executors.newSingleThreadExecutor { r ->
        Thread(r, "shuangxu-log").apply { isDaemon = true }
    }
    private val lock = Any()
    private val memory = ArrayDeque<String>()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var retentionDays: Int = DEFAULT_RETENTION_DAYS

    /**
     * 调试级日志是否落盘。
     *
     * 默认 **false**：亮屏、小组件刷新、闹钟重排这类事件一天能产生几百条 D 级日志，
     * 每条都要 open/append/close 一次文件，是纯白白耗电。关掉后它们只走 logcat
     * （用 adb 依然看得到），需要用户导出日志排查时再在设置里打开。
     */
    @Volatile
    private var verbose: Boolean = false

    private var linesSinceCheck = 0

    private fun dayFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun timeFormat() = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private fun stampFormat() = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)

    // ---------------------------------------------------------------- 生命周期

    fun init(context: Context, retention: Int = DEFAULT_RETENTION_DAYS, verbose: Boolean = false) {
        appContext = context.applicationContext
        retentionDays = normalizeRetention(retention)
        this.verbose = verbose
        io.execute { runCatching { ensureDir(context).mkdirs() } }
        i(
            "App",
            "启动 v${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) " +
                "${Build.MANUFACTURER} ${Build.MODEL} Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        )
        cleanup("启动")
    }

    fun setRetentionDays(days: Int) {
        retentionDays = normalizeRetention(days)
        i("Log", "日志保留期限改为 ${describeRetention()}")
        cleanup("修改保留期限")
    }

    /** 切换调试日志是否落盘；不改写历史文件，只影响之后的写入 */
    fun setVerbose(enabled: Boolean) {
        if (verbose == enabled) return
        verbose = enabled
        i("Log", "详细日志${if (enabled) "已开启（排查完记得关掉，会明显增加耗电）" else "已关闭"}")
    }

    fun isVerbose(): Boolean = verbose

    private fun normalizeRetention(days: Int): Int =
        if (days <= 0) 0 else days.coerceIn(1, 365)

    fun describeRetention(): String =
        if (retentionDays <= 0) "不自动清理（仅限制总大小）" else "保留 $retentionDays 天"

    // ---------------------------------------------------------------- 写日志

    fun d(tag: String, message: String) = write(LEVEL_DEBUG, "D", tag, message, null)
    fun i(tag: String, message: String) = write(LEVEL_INFO, "I", tag, message, null)
    fun w(tag: String, message: String, tr: Throwable? = null) = write(LEVEL_WARN, "W", tag, message, tr)
    fun e(tag: String, message: String, tr: Throwable? = null) = write(LEVEL_ERROR, "E", tag, message, tr)

    private fun write(priority: Int, level: String, tag: String, message: String, tr: Throwable?) {
        // 调试级默认不落盘：亮屏/刷新/重排这类高频事件只保留在 logcat 里，省磁盘也省电
        if (priority == LEVEL_DEBUG && !verbose) {
            runCatching {
                Log.println(priority, "Shuangxu/$tag", message + (tr?.let { "\n" + Log.getStackTraceString(it) } ?: ""))
            }
            return
        }
        val line = buildString {
            append(timeFormat().format(Date()))
            append(' ').append(level).append('/').append(tag).append(": ").append(message)
            if (tr != null) append('\n').append(Log.getStackTraceString(tr))
        }
        synchronized(lock) {
            memory.addLast(line)
            while (memory.size > MAX_MEMORY_LINES) memory.removeFirst()
            linesSinceCheck++
        }
        runCatching { Log.println(priority, "Shuangxu/$tag", message + (tr?.let { "\n" + Log.getStackTraceString(it) } ?: "")) }

        val ctx = appContext ?: return
        val needCheck = synchronized(lock) {
            if (linesSinceCheck >= CHECK_EVERY_LINES) {
                linesSinceCheck = 0
                true
            } else false
        }
        io.execute {
            runCatching { appendLine(ctx, line) }
            if (needCheck) runCatching { trim(ctx) }
        }
    }

    /** 同步把待写队列刷干净，导出/崩溃前调用 */
    fun flush(timeoutMs: Long = 1500) {
        runCatching {
            val f: Future<*> = io.submit { }
            f.get(timeoutMs, TimeUnit.MILLISECONDS)
        }
    }

    // ---------------------------------------------------------------- 文件

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME)

    private fun ensureDir(context: Context): File = dir(context).apply { if (!exists()) mkdirs() }

    private fun activeFile(context: Context): File =
        File(ensureDir(context), "log-${dayFormat().format(Date())}.txt")

    private fun appendLine(context: Context, line: String) {
        val file = activeFile(context)
        if (file.length() > MAX_ACTIVE_BYTES) {
            for (i in MAX_ARCHIVES - 1 downTo 1) {
                val from = File(file.parentFile, "${file.name}.$i")
                val to = File(file.parentFile, "${file.name}.${i + 1}")
                if (from.exists()) runCatching { from.renameTo(to) }
            }
            runCatching { file.renameTo(File(file.parentFile, "${file.name}.1")) }
        }
        activeFile(context).appendText(line + "\n")
    }

    private fun trim(context: Context) {
        val cutoff = System.currentTimeMillis() - retentionDays * 86_400_000L
        val files = ensureDir(context).listFiles()?.sortedBy { it.lastModified() } ?: return

        if (retentionDays > 0) {
            files.forEach { f ->
                if (f.lastModified() < cutoff) runCatching { f.delete() }
            }
        }

        val rest = ensureDir(context).listFiles()?.sortedBy { it.lastModified() } ?: return
        var total = rest.sumOf { it.length() }
        for (f in rest) {
            if (total <= MAX_TOTAL_BYTES) break
            val size = f.length()
            if (runCatching { f.delete() }.getOrDefault(false)) total -= size
        }
    }

    /** 清理过期日志，返回删掉的文件数 */
    fun cleanup(reason: String = "手动"): Int {
        val ctx = appContext ?: return 0
        flush()
        var removed = 0
        runCatching {
            val before = dir(ctx).listFiles()?.size ?: 0
            trim(ctx)
            val after = dir(ctx).listFiles()?.size ?: 0
            removed = (before - after).coerceAtLeast(0)
        }
        if (removed > 0) i("Log", "清理日志（$reason）：删除 $removed 个过期文件")
        return removed
    }

    fun sizeBytes(context: Context? = appContext): Long =
        context?.let { dir(it).listFiles()?.sumOf { f -> f.length() } } ?: 0L

    fun fileCount(context: Context? = appContext): Int =
        context?.let { dir(it).listFiles()?.size } ?: 0

    fun sizeText(context: Context? = appContext): String {
        val bytes = sizeBytes(context)
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> String.format(Locale.US, "%.1f MB", bytes / 1024f / 1024f)
        }
    }

    // ---------------------------------------------------------------- 导出

    /**
     * 把全部日志合并成一个带环境信息的文本文件，写到 cacheDir/exports。
     * 调用方负责分享或另存。导出后清掉上一次的导出文件，避免缓存堆积。
     */
    fun export(context: Context): File? = runCatching {
        flush()
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        outDir.listFiles()?.forEach { runCatching { it.delete() } }
        val out = File(outDir, "霜序日志-${stampFormat().format(Date())}.txt")

        out.printWriter(Charsets.UTF_8).use { writer ->
            writer.println("霜序 · 运行日志")
            writer.println("导出时间：${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            writer.println("应用版本：${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            writer.println("设备：${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            writer.println("ABI：${Build.SUPPORTED_ABIS.joinToString()}")
            writer.println("日志保留策略：${describeRetention()}")
            writer.println("日志占用：${sizeText(context)}，${fileCount(context)} 个文件")
            writer.println()

            val files = dir(context).listFiles()?.sortedBy { it.lastModified() }.orEmpty()
            if (files.isEmpty()) {
                writer.println("（磁盘上没有日志文件，以下为内存缓冲）")
            }
            files.forEach { file ->
                writer.println("──────── ${file.name} ────────")
                runCatching { writer.println(file.readText(Charsets.UTF_8).trimEnd()) }
                writer.println()
            }

            writer.println("──────── 本次进程内存缓冲（最近 ${memory.size} 行） ────────")
            synchronized(lock) { memory.forEach { writer.println(it) } }
        }

        i("Log", "导出日志：${out.name}（${out.length() / 1024} KB）")
        out
    }.onFailure { e("Log", "导出日志失败", it) }.getOrNull()

    /** 系统分享面板：微信 / QQ / 邮件 / 文件管理器 */
    fun share(context: Context, file: File): Boolean = runCatching {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "霜序运行日志")
            putExtra(Intent.EXTRA_TEXT, "霜序 v${BuildConfig.VERSION_NAME} 运行日志")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "导出运行日志").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
        true
    }.onFailure { e("Log", "调起分享失败", it) }.getOrDefault(false)

    /**
     * 另存到系统「下载/霜序」目录。Android 10 起走 MediaStore，无需存储权限；
     * 更低版本返回 null，让调用方退回分享方案。
     */
    fun saveToDownloads(context: Context, file: File): String? = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/霜序")
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { it.copyTo(out) }
        }
        i("Log", "日志已保存到下载目录：${file.name}")
        "下载/霜序/${file.name}"
    }.onFailure { e("Log", "保存到下载目录失败", it) }.getOrNull()

    // ---------------------------------------------------------------- 崩溃捕获

    /** 装到线程默认处理器上：崩溃先落盘，再交回系统原来的处理逻辑 */
    fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                e("Crash", "未捕获异常 thread=${thread.name}", throwable)
                flush()
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }
}
