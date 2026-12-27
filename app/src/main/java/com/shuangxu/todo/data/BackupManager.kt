package com.shuangxu.todo.data

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.shuangxu.todo.BuildConfig
import com.shuangxu.todo.reminder.HabitReminderScheduler
import com.shuangxu.todo.reminder.TaskReminderScheduler
import com.shuangxu.todo.util.AppLog
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 一份已生成的备份内容（等待写入用户选择的位置） */
data class BackupDraft(
    val json: String,
    val todoCount: Int,
    val noteCount: Int
)

/** 一份已校验、可恢复的备份 */
data class BackupPayload(
    val exportedAt: Long,
    val appVersion: String,
    val todos: List<Todo>,
    val notes: List<Note>
)

data class RestoreSummary(
    val todoCount: Int,
    val noteCount: Int
)

/** 备份 / 恢复过程中可以直接展示给用户的错误 */
class BackupException(message: String) : Exception(message)

/**
 * 待办 + 笔记的本地 JSON 备份。
 *
 * 导出一个自描述的信封：`format` 标识、格式版本、导出时间、应用版本，以及完整的
 * `todos` / `notes` 数组。恢复时先完整校验并归一化，再整体替换两个仓储，最后强制重排
 * 提醒；任何一步解析或校验失败都不会触碰现有数据。
 */
object BackupManager {

    private const val FORMAT = "shuangxu-backup"
    private const val FORMAT_VERSION = 1
    private const val MAX_BACKUP_BYTES = 16 * 1024 * 1024

    private val VALID_REPEATS = setOf("none", "daily", "weekly", "monthly", "workday")
    private val CHECK_IN_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}")

    private val gson = Gson()
    private val pretty = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    // ------------------------------------------------------------------ 导出

    /** 把当前全部待办与笔记打包成 JSON 文本；纯读取，不修改任何数据 */
    fun createBackup(context: Context): BackupDraft {
        val app = context.applicationContext
        val todos = TodoRepository.get(app).todos.value
        val notes = NoteRepository.get(app).notes.value
        val exportedAt = System.currentTimeMillis()

        val root = JsonObject().apply {
            addProperty("format", FORMAT)
            addProperty("formatVersion", FORMAT_VERSION)
            addProperty("exportedAt", exportedAt)
            addProperty("appVersion", BuildConfig.VERSION_NAME)
            addProperty("appVersionCode", BuildConfig.VERSION_CODE)
            addProperty("todoCount", todos.size)
            addProperty("noteCount", notes.size)
            add(
                "todos",
                pretty.toJsonTree(todos, object : TypeToken<List<Todo>>() {}.type)
            )
            add(
                "notes",
                pretty.toJsonTree(notes, object : TypeToken<List<Note>>() {}.type)
            )
        }
        return BackupDraft(pretty.toJson(root), todos.size, notes.size)
    }

    fun suggestFileName(now: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        return "shuangxu-backup-$stamp.json"
    }

    /** 写入用户通过系统文件选择器选定的位置（覆盖同名文件） */
    fun writeToUri(context: Context, uri: Uri, json: String) {
        try {
            val resolver = context.contentResolver
            val out = resolver.openOutputStream(uri, "wt")
                ?: resolver.openOutputStream(uri, "w")
                ?: throw BackupException("无法打开所选保存位置")
            out.use {
                it.write(json.toByteArray(Charsets.UTF_8))
                it.flush()
            }
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            AppLog.e("Backup", "写入备份文件失败", e)
            throw BackupException("写入备份文件失败，请检查存储空间或换个位置重试")
        }
    }

    // ------------------------------------------------------------------ 读取与解析

    /** 从系统文件选择器返回的 Uri 读取并校验备份；失败抛出带中文说明的 [BackupException] */
    fun readFromUri(context: Context, uri: Uri): BackupPayload {
        val text = try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw BackupException("无法读取所选文件，请确认文件仍存在且可访问")
            input.use { readLimited(it) }
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            AppLog.w("Backup", "读取备份文件失败", e)
            throw BackupException("无法读取所选文件，请确认文件仍存在且可访问")
        }
        return parse(text)
    }

    private fun readLimited(input: InputStream): String {
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_BACKUP_BYTES) {
                throw BackupException("备份文件过大（超过 16 MB），已取消读取")
            }
            out.write(buffer, 0, read)
        }
        return out.toString("UTF-8")
    }

    /** 严格校验信封与每条记录；无效或损坏的文件不会产生任何可写入的数据 */
    fun parse(json: String): BackupPayload {
        if (json.isBlank()) throw BackupException("备份文件是空的，无法恢复")
        val parsed = try {
            JsonParser.parseString(json)
        } catch (e: Exception) {
            throw BackupException("备份文件已损坏：不是有效的 JSON 文件")
        }
        val root = parsed?.takeIf { it.isJsonObject }?.asJsonObject
            ?: throw BackupException("备份文件无效：内容格式不正确")

        val format = root.get("format")?.takeIf { it.isStringPrimitive() }?.asString
        if (format != FORMAT) {
            throw BackupException("备份文件无效：不是霜序生成的备份文件")
        }

        val version = root.get("formatVersion")?.takeIf { it.isNumberPrimitive() }?.asInt
            ?: throw BackupException("备份文件已损坏：缺少格式版本")
        if (version <= 0) {
            throw BackupException("备份文件已损坏：格式版本无效")
        }
        if (version > FORMAT_VERSION) {
            throw BackupException("备份文件来自更新版本的应用（格式 v$version），请先更新霜序再恢复")
        }

        val todosEl = root.get("todos")
        val notesEl = root.get("notes")
        if (todosEl == null || !todosEl.isJsonArray || notesEl == null || !notesEl.isJsonArray) {
            throw BackupException("备份文件已损坏：缺少待办或笔记列表")
        }

        val exportedAt = root.get("exportedAt")?.takeIf { it.isNumberPrimitive() }?.asLong ?: 0L
        val appVersion = root.get("appVersion")?.takeIf { it.isStringPrimitive() }?.asString ?: ""

        return BackupPayload(
            exportedAt = exportedAt,
            appVersion = appVersion,
            todos = parseTodos(todosEl.asJsonArray),
            notes = parseNotes(notesEl.asJsonArray)
        )
    }

    private fun parseTodos(array: JsonArray): List<Todo> {
        val seenIds = HashSet<String>()
        val result = ArrayList<Todo>(array.size())
        array.forEachIndexed { index, element ->
            val label = "第 ${index + 1} 条待办"
            if (!element.isJsonObject) {
                throw BackupException("备份文件已损坏：$label 格式不正确")
            }
            val raw = try {
                gson.fromJson(element, Todo::class.java)
            } catch (e: Exception) {
                null
            } ?: throw BackupException("备份文件已损坏：$label 无法解析")

            val id: String? = raw.id
            if (id.isNullOrBlank()) {
                throw BackupException("备份文件已损坏：$label 缺少 ID")
            }
            if (!seenIds.add(id)) {
                throw BackupException("备份文件已损坏：$label 与前面的待办 ID 重复")
            }
            result += normalizeTodo(raw, id)
        }
        return result
    }

    private fun parseNotes(array: JsonArray): List<Note> {
        val seenIds = HashSet<String>()
        val result = ArrayList<Note>(array.size())
        array.forEachIndexed { index, element ->
            val label = "第 ${index + 1} 条笔记"
            if (!element.isJsonObject) {
                throw BackupException("备份文件已损坏：$label 格式不正确")
            }
            val raw = try {
                gson.fromJson(element, Note::class.java)
            } catch (e: Exception) {
                null
            } ?: throw BackupException("备份文件已损坏：$label 无法解析")

            val id: String? = raw.id
            if (id.isNullOrBlank()) {
                throw BackupException("备份文件已损坏：$label 缺少 ID")
            }
            if (!seenIds.add(id)) {
                throw BackupException("备份文件已损坏：$label 与前面的笔记 ID 重复")
            }
            result += normalizeNote(raw, id)
        }
        return result
    }

    /** Gson 走 Unsafe 分配，旧字段缺失时引用类型会是 null —— 这里统一补回安全默认值 */
    private fun normalizeTodo(raw: Todo, id: String): Todo {
        val title: String? = raw.title
        val note: String? = raw.note
        val repeatRule: String? = raw.repeatRule
        val rawTags: List<String?>? = raw.tags
        val kind: String? = raw.kind
        val rawCheckIns: List<String?>? = raw.checkIns
        val alarmStyle: String? = raw.alarmStyle
        val rawMilestones: List<Milestone?>? = raw.milestones
        val now = System.currentTimeMillis()

        val tags = rawTags.orEmpty()
            .mapNotNull { item -> item?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val checkIns = rawCheckIns?.let { list ->
            list.mapNotNull { item -> item?.trim() }
                .filter { CHECK_IN_PATTERN.matches(it) }
                .distinct()
                .sorted()
        }
        val normalizedKind = kind?.takeIf {
            it == Todo.KIND_TASK || it == Todo.KIND_LONGTERM || it == Todo.KIND_HABIT
        }
        val normalizedAlarm = if (alarmStyle == Todo.ALARM_CLOCK) {
            Todo.ALARM_CLOCK
        } else {
            Todo.ALARM_NOTIFICATION
        }
        // 里程碑：旧备份没有这个字段；只保留有标题的条目并补齐缺失 / 重复的 id。
        // 只有长期任务才保留里程碑，其它类型即使混进脏数据也清掉。
        val seenMilestoneIds = HashSet<String>()
        val milestones = if (normalizedKind == Todo.KIND_LONGTERM) {
            rawMilestones.orEmpty().mapNotNull { item ->
                if (item == null) return@mapNotNull null
                val rawTitle: String? = item.title
                val title = rawTitle?.trim().orEmpty()
                if (title.isEmpty()) return@mapNotNull null
                val rawId: String? = item.id
                val id = rawId?.takeIf { it.isNotBlank() && seenMilestoneIds.add(it) }
                    ?: java.util.UUID.randomUUID().toString().also { seenMilestoneIds.add(it) }
                val done = item.done
                Milestone(
                    id = id,
                    title = title.take(80),
                    done = done,
                    doneAt = if (done) item.doneAt.coerceAtLeast(0L) else 0L
                )
            }
        } else {
            emptyList()
        }

        return raw.copy(
            id = id,
            title = title ?: "",
            note = note ?: "",
            dueAt = raw.dueAt.coerceAtLeast(0L),
            startAt = raw.startAt.coerceAtLeast(0L),
            endAt = raw.endAt.coerceAtLeast(0L),
            priority = raw.priority.coerceIn(0, 2),
            reminderMinutes = if (raw.reminderMinutes < 0) -1 else raw.reminderMinutes,
            repeatRule = repeatRule?.takeIf { it in VALID_REPEATS } ?: "none",
            tags = tags,
            createdAt = if (raw.createdAt > 0L) raw.createdAt else now,
            doneAt = raw.doneAt.coerceAtLeast(0L),
            kind = normalizedKind,
            spanStartDay = raw.spanStartDay.coerceAtLeast(0L),
            spanEndDay = raw.spanEndDay.coerceAtLeast(0L),
            checkIns = checkIns,
            remindMinuteOfDay = raw.remindMinuteOfDay?.takeIf { it in 0..1439 },
            alarmStyle = normalizedAlarm,
            milestones = milestones.takeIf { it.isNotEmpty() }
        )
    }

    private fun normalizeNote(raw: Note, id: String): Note {
        val title: String? = raw.title
        val content: String? = raw.content
        val rawTags: List<String?>? = raw.tags
        val now = System.currentTimeMillis()
        val createdAt = if (raw.createdAt > 0L) raw.createdAt else now
        val updatedAt = if (raw.updatedAt > 0L) raw.updatedAt else createdAt

        return raw.copy(
            id = id,
            title = title ?: "",
            content = content ?: "",
            tags = rawTags.orEmpty()
                .mapNotNull { item -> item?.trim() }
                .filter { it.isNotEmpty() }
                .distinct(),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun com.google.gson.JsonElement.isStringPrimitive(): Boolean =
        isJsonPrimitive && asJsonPrimitive.isString

    private fun com.google.gson.JsonElement.isNumberPrimitive(): Boolean =
        isJsonPrimitive && asJsonPrimitive.isNumber

    // ------------------------------------------------------------------ 恢复

    /**
     * 用备份内容整体替换当前全部待办与笔记。
     * 解析校验已在 [parse] 完成；这里只做写入，若写入中途失败则尝试回滚旧数据。
     */
    fun restore(context: Context, payload: BackupPayload): RestoreSummary {
        val app = context.applicationContext
        val todoRepo = TodoRepository.get(app)
        val noteRepo = NoteRepository.get(app)
        val oldTodos = todoRepo.todos.value
        val oldNotes = noteRepo.notes.value

        try {
            todoRepo.replaceAll(payload.todos)
            noteRepo.replaceAll(payload.notes)
        } catch (e: Exception) {
            AppLog.e("Backup", "恢复备份失败，尝试回滚", e)
            runCatching { todoRepo.replaceAll(oldTodos) }
                .onFailure { AppLog.e("Backup", "回滚待办数据失败", it) }
            runCatching { noteRepo.replaceAll(oldNotes) }
                .onFailure { AppLog.e("Backup", "回滚笔记数据失败", it) }
            throw BackupException("写入本地数据失败，已回滚到恢复前的数据")
        }

        // 恢复出来的事项提醒要立刻重建：force=true 不受状态签名去重影响
        runCatching { HabitReminderScheduler.sync(app, force = true) }
        runCatching { TaskReminderScheduler.sync(app, force = true) }

        AppLog.i(
            "Backup",
            "已从备份恢复：${payload.todos.size} 条待办、${payload.notes.size} 条笔记" +
                "（备份于 ${formatTime(payload.exportedAt)}）"
        )
        return RestoreSummary(payload.todos.size, payload.notes.size)
    }

    fun formatTime(ms: Long): String {
        if (ms <= 0L) return "未知时间"
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
    }
}
