package com.roozyar.app.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One thing that happened to a task. Written by the task use cases so UI, planner and assistant all leave the same trail.
 * [type] is a TaskEventType name; the due fields are only set for RESCHEDULED.
 */
@Entity(
    tableName = "task_events",
    foreignKeys = [ForeignKey(TaskEntity::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["taskId"]), Index(value = ["atEpochMillis"])],
)
data class TaskEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val type: String,
    val atEpochMillis: Long,
    val fromDueEpochMillis: Long? = null,
    val toDueEpochMillis: Long? = null,
)

/** Audit trail of significant operations, including those run by the assistant. [source] is an ActionSource name. */
@Entity(tableName = "action_log", indices = [Index(value = ["atEpochMillis"])])
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atEpochMillis: Long,
    val source: String,
    val toolId: String,
    val argsJson: String,
    val summary: String,
    val success: Boolean,
    /** Everything needed to reverse the action, if it can be reversed. */
    val undoJson: String? = null,
    val undone: Boolean = false,
)
