package com.shuangxu.todo.data

import java.util.UUID

/**
 * 一条笔记。与 [Todo] 分开存储：笔记没有「完成」概念，也不进日历、小组件和提醒，
 * 混在待办表里会让每一处过滤条件都要多一个 if。
 *
 * @param content 正文，允许为空（只有标题也算笔记）
 */
data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** 列表里用作标题的兜底：只有正文时取第一行 */
    val displayTitle: String
        get() = title.ifBlank {
            content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(40).orEmpty()
        }.ifBlank { "无标题笔记" }

    /** 正文预览：标题已占用首行时，预览跳过它，避免同一句话出现两次 */
    val preview: String
        get() {
            val body = if (title.isBlank()) {
                content.lineSequence().drop(1).joinToString("\n").trim()
            } else {
                content.trim()
            }
            return body.replace(Regex("\\s+"), " ").trim()
        }
}
