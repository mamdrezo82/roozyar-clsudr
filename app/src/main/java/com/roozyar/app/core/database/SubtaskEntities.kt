package com.roozyar.app.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** One checklist item of a task. Deleted together with its task. */
@Entity(
    tableName = "subtasks",
    foreignKeys = [ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["taskId"])],
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    @ColumnInfo(defaultValue = "0") val done: Boolean = false,
    @ColumnInfo(defaultValue = "0") val position: Int = 0,
)

data class SubtaskProgressRow(val taskId: Long, val total: Int, val done: Int)

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY position, id")
    suspend fun forTask(taskId: Long): List<SubtaskEntity>

    @Query("SELECT taskId AS taskId, COUNT(*) AS total, COALESCE(SUM(done), 0) AS done FROM subtasks GROUP BY taskId")
    fun observeProgress(): Flow<List<SubtaskProgressRow>>

    @Insert
    suspend fun insertAll(items: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: Long)
}
