package com.roozyar.app.domain.repository

import com.roozyar.app.domain.model.Subtask
import com.roozyar.app.domain.model.SubtaskProgress
import kotlinx.coroutines.flow.Flow

interface SubtaskRepository {
    suspend fun get(taskId: Long): List<Subtask>

    /** Replaces the whole checklist of a task (blank titles are dropped, order is kept). */
    suspend fun replace(taskId: Long, items: List<Subtask>)

    /** Progress for every task that has a checklist, by task id. */
    fun observeProgress(): Flow<Map<Long, SubtaskProgress>>
}
