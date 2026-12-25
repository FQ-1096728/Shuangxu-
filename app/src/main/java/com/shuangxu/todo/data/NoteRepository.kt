package com.shuangxu.todo.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 笔记仓储。与 [TodoRepository] 同样的 SharedPreferences + Gson 方案，独立命名空间，
 * 互不影响：清空待办不会带走笔记，反之亦然。
 */
class NoteRepository private constructor(private val context: Context) {

    private val prefs = context.getSharedPreferences("shuangxu_notes", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _notes = MutableStateFlow(sort(load()))
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    /** 置顶在前，其余按最近修改排序 */
    private fun sort(list: List<Note>): List<Note> =
        list.sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })

    private fun load(): List<Note> = try {
        val json = prefs.getString(KEY_DATA, null)
        if (json.isNullOrBlank()) emptyList()
        else gson.fromJson<List<Note>>(json, object : TypeToken<List<Note>>() {}.type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(list: List<Note>) {
        val ordered = sort(list)
        _notes.value = ordered
        prefs.edit().putString(KEY_DATA, gson.toJson(ordered)).apply()
    }

    fun add(
        title: String,
        content: String,
        tags: List<String> = emptyList(),
        pinned: Boolean = false
    ): Note {
        val now = System.currentTimeMillis()
        val note = Note(
            title = title.trim(),
            content = content.trim(),
            tags = tags,
            pinned = pinned,
            createdAt = now,
            updatedAt = now
        )
        save(listOf(note) + _notes.value)
        return note
    }

    /** 内容变化要刷新 updatedAt，否则列表顺序不会跟着动 */
    fun update(note: Note) {
        save(_notes.value.map {
            if (it.id == note.id) note.copy(updatedAt = System.currentTimeMillis()) else it
        })
    }

    fun delete(id: String) {
        save(_notes.value.filterNot { it.id == id })
    }

    /** 备份恢复：用备份中的全部笔记整体替换当前数据（保留原 id / 时间 / 标签等） */
    fun replaceAll(list: List<Note>) {
        save(list)
    }

    fun togglePin(id: String) {
        save(_notes.value.map { if (it.id == id) it.copy(pinned = !it.pinned) else it })
    }

    fun find(id: String): Note? = _notes.value.firstOrNull { it.id == id }

    companion object {
        private const val KEY_DATA = "data"

        @Volatile
        private var instance: NoteRepository? = null

        fun get(context: Context): NoteRepository = instance ?: synchronized(this) {
            instance ?: NoteRepository(context.applicationContext).also { instance = it }
        }
    }
}
