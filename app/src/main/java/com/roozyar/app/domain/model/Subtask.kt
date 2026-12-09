package com.roozyar.app.domain.model

/** A checklist item inside a task. */
data class Subtask(val id: Long, val title: String, val done: Boolean)

/** How many checklist items of a task are done. */
data class SubtaskProgress(val done: Int, val total: Int) {
    val isComplete get() = total > 0 && done >= total
}
