package com.roozyar.app.domain.model

import java.time.Instant

enum class TaskEventType { CREATED, RESCHEDULED, COMPLETED, REOPENED }

/** [fromDue]/[toDue] are only set for [TaskEventType.RESCHEDULED]; [toDue] is null when the deadline was removed. */
data class TaskEvent(
    val id: Long,
    val taskId: Long,
    val type: TaskEventType,
    val at: Instant,
    val fromDue: Instant? = null,
    val toDue: Instant? = null,
)

/** How many times each task's existing deadline was changed. Tasks never rescheduled are absent. */
fun rescheduleCounts(events: List<TaskEvent>): Map<Long, Int> =
    events.filter { it.type == TaskEventType.RESCHEDULED }.groupingBy { it.taskId }.eachCount()

enum class ActionSource { USER, AI, SYSTEM }

data class ActionLogEntry(
    val id: Long,
    val at: Instant,
    val source: ActionSource,
    val toolId: String,
    val argsJson: String,
    val summary: String,
    val success: Boolean,
    val undoJson: String? = null,
    val undone: Boolean = false,
) {
    val canUndo: Boolean get() = success && !undone && undoJson != null
}
