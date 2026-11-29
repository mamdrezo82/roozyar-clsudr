package com.roozyar.app.data.repository

import com.roozyar.app.core.database.ActionLogDao
import com.roozyar.app.core.database.ActionLogEntity
import com.roozyar.app.core.database.TaskEventEntity
import com.roozyar.app.core.database.TaskHistoryDao
import com.roozyar.app.domain.model.ActionLogEntry
import com.roozyar.app.domain.model.ActionSource
import com.roozyar.app.domain.model.TaskEvent
import com.roozyar.app.domain.model.TaskEventType
import com.roozyar.app.domain.repository.ActionLogRepository
import com.roozyar.app.domain.repository.TaskHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

fun TaskEventEntity.toDomain() = TaskEvent(
    id = id,
    taskId = taskId,
    type = runCatching { TaskEventType.valueOf(type) }.getOrDefault(TaskEventType.CREATED),
    at = Instant.ofEpochMilli(atEpochMillis),
    fromDue = fromDueEpochMillis?.let(Instant::ofEpochMilli),
    toDue = toDueEpochMillis?.let(Instant::ofEpochMilli),
)

fun TaskEvent.toEntity() = TaskEventEntity(
    id = id, taskId = taskId, type = type.name, atEpochMillis = at.toEpochMilli(),
    fromDueEpochMillis = fromDue?.toEpochMilli(), toDueEpochMillis = toDue?.toEpochMilli(),
)

fun ActionLogEntity.toDomain() = ActionLogEntry(
    id = id,
    at = Instant.ofEpochMilli(atEpochMillis),
    source = runCatching { ActionSource.valueOf(source) }.getOrDefault(ActionSource.SYSTEM),
    toolId = toolId,
    argsJson = argsJson,
    summary = summary,
    success = success,
    undoJson = undoJson,
    undone = undone,
)

fun ActionLogEntry.toEntity() = ActionLogEntity(
    id = id, atEpochMillis = at.toEpochMilli(), source = source.name, toolId = toolId, argsJson = argsJson,
    summary = summary, success = success, undoJson = undoJson, undone = undone,
)

class TaskHistoryRepositoryImpl @Inject constructor(private val dao: TaskHistoryDao) : TaskHistoryRepository {
    override suspend fun record(event: TaskEvent) {
        dao.insert(event.toEntity())
    }

    override fun observeEvents(): Flow<List<TaskEvent>> = dao.observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun eventsFor(taskId: Long): List<TaskEvent> = dao.forTask(taskId).map { it.toDomain() }
}

class ActionLogRepositoryImpl @Inject constructor(private val dao: ActionLogDao) : ActionLogRepository {
    override suspend fun record(entry: ActionLogEntry): Long = dao.insert(entry.toEntity())

    override fun observeRecent(limit: Int): Flow<List<ActionLogEntry>> = dao.observeRecent(limit).map { l -> l.map { it.toDomain() } }

    override suspend fun get(id: Long): ActionLogEntry? = dao.getById(id)?.toDomain()

    override suspend fun markUndone(id: Long) = dao.markUndone(id)
}
