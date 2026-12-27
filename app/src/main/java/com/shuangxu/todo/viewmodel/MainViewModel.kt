package com.shuangxu.todo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.shuangxu.todo.data.Milestone
import com.shuangxu.todo.data.Note
import com.shuangxu.todo.data.NoteRepository
import com.shuangxu.todo.data.PreferencesRepository
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.data.TodoRepository
import com.shuangxu.todo.island.SuperIslandManager

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val todoRepo = TodoRepository.get(app)
    private val noteRepo = NoteRepository.get(app)
    private val prefRepo = PreferencesRepository.get(app)

    val todos = todoRepo.todos
    val notes = noteRepo.notes
    val prefs = prefRepo.prefs

    fun add(
        title: String,
        note: String,
        dueAt: Long,
        priority: Int,
        startAt: Long = 0L,
        endAt: Long = 0L,
        allDay: Boolean = false,
        reminderMinutes: Int = -1,
        repeatRule: String = "none",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        kind: String = Todo.KIND_TASK,
        spanStartDay: Long = 0L,
        spanEndDay: Long = 0L,
        remindMinuteOfDay: Int = -1,
        alarmStyle: String = Todo.ALARM_NOTIFICATION,
        milestones: List<Milestone> = emptyList()
    ) = todoRepo.add(
        title, note, dueAt, priority, startAt, endAt, allDay,
        reminderMinutes, repeatRule, tags, pinned, kind, spanStartDay, spanEndDay,
        remindMinuteOfDay, alarmStyle, milestones
    )

    fun update(todo: Todo) = todoRepo.update(todo)

    fun toggleMilestone(id: String, milestoneId: String) = todoRepo.toggleMilestone(id, milestoneId)

    fun duplicate(id: String) = todoRepo.duplicate(id)

    fun toggle(id: String) = todoRepo.toggle(id)

    fun delete(id: String) = todoRepo.delete(id)

    fun clearCompleted() = todoRepo.clearCompleted()

    fun setCornerRadius(value: Int) = prefRepo.setCornerRadius(value)

    fun setNavOrder(order: List<String>) = prefRepo.setNavOrder(order)

    fun setIslandEnabled(enabled: Boolean) {
        prefRepo.setIslandEnabled(enabled)
        if (!enabled) SuperIslandManager.dismiss(getApplication())
    }

    fun setWidgetShowDone(show: Boolean) = prefRepo.setWidgetShowDone(show)

    fun setHapticFeedback(enabled: Boolean) = prefRepo.setHapticFeedback(enabled)

    fun setThemeMode(mode: Int) = prefRepo.setThemeMode(mode)

    fun setGlassScale(value: Float) = prefRepo.setGlassScale(value)

    fun addCustomTag(tag: String) = prefRepo.addCustomTag(tag)

    fun setLogRetentionDays(days: Int) = prefRepo.setLogRetentionDays(days)

    fun setLogVerbose(enabled: Boolean) = prefRepo.setLogVerbose(enabled)

    /** 今日页排序/分组方式：0=智能 2=按优先级分组 3=按任务类型分组 */
    fun setTodaySortMode(mode: Int) = prefRepo.setTodaySortMode(mode)

    fun find(id: String) = todoRepo.find(id)

    // ------------------------------------------------------------------ 笔记

    fun addNote(title: String, content: String, tags: List<String> = emptyList(), pinned: Boolean = false) =
        noteRepo.add(title, content, tags, pinned)

    fun updateNote(note: Note) = noteRepo.update(note)

    fun deleteNote(id: String) = noteRepo.delete(id)

    fun toggleNotePin(id: String) = noteRepo.togglePin(id)

    fun findNote(id: String) = noteRepo.find(id)

    /** 手动刷新超级岛（设置页按钮） */
    fun refreshIsland() = SuperIslandManager.sync(getApplication())
}
