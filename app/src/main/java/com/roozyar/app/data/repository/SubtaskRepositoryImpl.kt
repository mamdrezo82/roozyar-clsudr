package com.roozyar.app.data.repository

import androidx.room.withTransaction
import com.roozyar.app.core.database.RoozYarDatabase
import com.roozyar.app.core.database.SubtaskDao
import com.roozyar.app.core.database.SubtaskEntity
import com.roozyar.app.domain.model.Subtask
import com.roozyar.app.domain.model.SubtaskProgress
import com.roozyar.app.domain.repository.SubtaskRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SubtaskRepositoryImpl @Inject constructor(
    private val db: RoozYarDatabase,
    private val dao: SubtaskDao,
) : SubtaskRepository {
    override suspend fun get(taskId: Long): List<Subtask> =
        dao.forTask(taskId).map { Subtask(it.id, it.title, it.done) }

    override suspend fun replace(taskId: Long, items: List<Subtask>) {
        db.withTransaction {
            dao.deleteForTask(taskId)
            dao.insertAll(
                items.filter { it.title.isNotBlank() }
                    .mapIndexed { i, s -> SubtaskEntity(taskId = taskId, title = s.title.trim().take(200), done = s.done, position = i) },
            )
        }
    }

    override fun observeProgress(): Flow<Map<Long, SubtaskProgress>> =
        dao.observeProgress().map { rows -> rows.associate { it.taskId to SubtaskProgress(it.done, it.total) } }
}
