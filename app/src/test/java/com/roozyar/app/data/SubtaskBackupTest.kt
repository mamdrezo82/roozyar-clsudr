package com.roozyar.app.data

import com.roozyar.app.core.database.SubtaskEntity
import com.roozyar.app.core.database.TaskEntity
import com.roozyar.app.domain.repository.BackupFormatException
import com.roozyar.app.data.backup.BackupJson
import com.roozyar.app.data.backup.BackupSnapshot
import com.roozyar.app.domain.model.SubtaskProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SubtaskBackupTest {
    private val task = TaskEntity(id = 1, title = "t", createdAtEpochMillis = 1, updatedAtEpochMillis = 1)
    private val items = listOf(
        SubtaskEntity(1, 1, "first", done = true, position = 0),
        SubtaskEntity(2, 1, "second", done = false, position = 1),
    )

    @Test
    fun checklistSurvivesBackupAndRestoreFormat() {
        val json = BackupJson.toJson(BackupSnapshot(tasks = listOf(task), subtasks = items), 123L)
        assertEquals(items, BackupJson.parse(json).subtasks)
    }

    @Test
    fun oldBackupsWithoutChecklistsStillLoad() {
        val json = BackupJson.toJson(BackupSnapshot(tasks = listOf(task)), 123L)
        val withoutKey = org.json.JSONObject(json).also { it.remove("subtasks") }.toString()
        assertTrue(BackupJson.parse(withoutKey).subtasks.isEmpty())
    }

    @Test
    fun checklistItemOfMissingTaskIsRejected() {
        val json = BackupJson.toJson(BackupSnapshot(tasks = emptyList(), subtasks = items), 123L)
        try {
            BackupJson.parse(json)
            fail("expected BackupFormatException")
        } catch (_: BackupFormatException) {
        }
    }

    @Test
    fun progressKnowsWhenAChecklistIsComplete() {
        assertTrue(SubtaskProgress(3, 3).isComplete)
        assertFalse(SubtaskProgress(2, 3).isComplete)
        assertFalse(SubtaskProgress(0, 0).isComplete)
    }
}
