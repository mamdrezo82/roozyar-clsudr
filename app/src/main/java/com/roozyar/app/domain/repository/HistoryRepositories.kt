package com.roozyar.app.domain.repository

import com.roozyar.app.domain.model.ActionLogEntry
import com.roozyar.app.domain.model.TaskEvent
import kotlinx.coroutines.flow.Flow

interface TaskHistoryRepository {
    suspend fun record(event: TaskEvent)
    fun observeEvents(): Flow<List<TaskEvent>>
    suspend fun eventsFor(taskId: Long): List<TaskEvent>
}

interface ActionLogRepository {
    suspend fun record(entry: ActionLogEntry): Long
    fun observeRecent(limit: Int = 100): Flow<List<ActionLogEntry>>
    suspend fun get(id: Long): ActionLogEntry?
    suspend fun markUndone(id: Long)
}
