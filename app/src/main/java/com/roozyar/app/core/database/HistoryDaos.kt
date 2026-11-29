package com.roozyar.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskHistoryDao {
    @Insert
    suspend fun insert(event: TaskEventEntity): Long

    @Query("SELECT * FROM task_events ORDER BY atEpochMillis DESC")
    fun observeAll(): Flow<List<TaskEventEntity>>

    @Query("SELECT * FROM task_events WHERE taskId = :taskId ORDER BY atEpochMillis ASC, id ASC")
    suspend fun forTask(taskId: Long): List<TaskEventEntity>
}

@Dao
interface ActionLogDao {
    @Insert
    suspend fun insert(entry: ActionLogEntity): Long

    @Query("SELECT * FROM action_log ORDER BY atEpochMillis DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ActionLogEntity>>

    @Query("SELECT * FROM action_log WHERE id = :id")
    suspend fun getById(id: Long): ActionLogEntity?

    @Query("UPDATE action_log SET undone = 1 WHERE id = :id")
    suspend fun markUndone(id: Long)
}
