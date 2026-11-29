package com.roozyar.app.domain

import com.roozyar.app.domain.model.ActionLogEntry
import com.roozyar.app.domain.model.ActionSource
import com.roozyar.app.domain.model.TaskEvent
import com.roozyar.app.domain.model.TaskEventType
import com.roozyar.app.domain.model.TaskRepeat
import com.roozyar.app.domain.model.TaskStatus
import com.roozyar.app.domain.model.rescheduleCounts
import com.roozyar.app.domain.usecase.SaveTaskUseCase
import com.roozyar.app.domain.usecase.SetTaskStatusUseCase
import com.roozyar.app.task
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class TaskHistoryTest {
    private val now = Instant.parse("2026-11-11T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val dueA = Instant.parse("2026-11-12T00:00:00Z")
    private val dueB = Instant.parse("2026-11-14T00:00:00Z")

    private class Env {
        val repo = FakeTaskRepository()
        val history = FakeTaskHistory()
        val scheduler = FakeReminderScheduler()
    }

    private fun Env.save(clock: Clock) = SaveTaskUseCase(repo, clock, scheduler, history)
    private fun Env.status(clock: Clock) = SetTaskStatusUseCase(repo, clock, scheduler, history)

    @Test
    fun newTaskRecordsCreated() = runTest {
        val e = Env()
        val id = e.save(clock)(task(id = 0))
        assertEquals(listOf(TaskEventType.CREATED), e.history.eventsFor(id).map { it.type })
    }

    @Test
    fun changingAnExistingDeadlineRecordsARescheduleWithBothValues() = runTest {
        val e = Env()
        val id = e.save(clock)(task(id = 0, dueAt = dueA))
        val stored = e.repo.getTask(id)!!
        e.save(clock)(stored.copy(dueAt = dueB))
        val moved = e.history.eventsFor(id).last()
        assertEquals(TaskEventType.RESCHEDULED, moved.type)
        assertEquals(dueA, moved.fromDue)
        assertEquals(dueB, moved.toDue)
    }

    @Test
    fun removingADeadlineIsARescheduleToNothing() = runTest {
        val e = Env()
        val id = e.save(clock)(task(id = 0, dueAt = dueA))
        e.save(clock)(e.repo.getTask(id)!!.copy(dueAt = null))
        val moved = e.history.eventsFor(id).last()
        assertEquals(TaskEventType.RESCHEDULED, moved.type)
        assertNull(moved.toDue)
    }

    @Test
    fun otherEditsAndFirstDeadlineAreNotReschedules() = runTest {
        val e = Env()
        val id = e.save(clock)(task(id = 0))
        val stored = e.repo.getTask(id)!!
        e.save(clock)(stored.copy(title = "عنوان جدید"))
        e.save(clock)(e.repo.getTask(id)!!.copy(dueAt = dueA)) // first deadline
        assertEquals(listOf(TaskEventType.CREATED), e.history.eventsFor(id).map { it.type })
        e.save(clock)(e.repo.getTask(id)!!.copy(dueAt = dueA, description = "x")) // same deadline
        assertEquals(1, e.history.eventsFor(id).size)
    }

    @Test
    fun completingAndReopeningAreRecorded() = runTest {
        val e = Env()
        val id = e.save(clock)(task(id = 0))
        e.status(clock)(id, TaskStatus.DONE)
        e.status(clock)(id, TaskStatus.OPEN)
        assertEquals(
            listOf(TaskEventType.CREATED, TaskEventType.COMPLETED, TaskEventType.REOPENED),
            e.history.eventsFor(id).map { it.type },
        )
    }

    @Test
    fun theNextOccurrenceOfARepeatingTaskStartsItsOwnHistory() = runTest {
        val e = Env()
        val id = e.save(clock)(task(id = 0, dueAt = dueA).copy(repeat = TaskRepeat.DAILY))
        e.status(clock)(id, TaskStatus.DONE)
        val newId = e.repo.tasks.value.first { it.id != id }.id
        assertEquals(listOf(TaskEventType.CREATED), e.history.eventsFor(newId).map { it.type })
        assertTrue(e.history.eventsFor(id).any { it.type == TaskEventType.COMPLETED })
    }

    @Test
    fun rescheduleCountsOnlyCountReschedules() {
        val ev = listOf(
            TaskEvent(1, 5, TaskEventType.CREATED, now),
            TaskEvent(2, 5, TaskEventType.RESCHEDULED, now),
            TaskEvent(3, 5, TaskEventType.RESCHEDULED, now),
            TaskEvent(4, 6, TaskEventType.RESCHEDULED, now),
            TaskEvent(5, 7, TaskEventType.COMPLETED, now),
        )
        assertEquals(mapOf(5L to 2, 6L to 1), rescheduleCounts(ev))
    }

    @Test
    fun anActionCanOnlyBeUndoneOnceAndOnlyIfItSucceededWithUndoData() {
        val base = ActionLogEntry(1, now, ActionSource.AI, "tasks.create", "{}", "s", true, undoJson = "{}")
        assertTrue(base.canUndo)
        assertFalse(base.copy(undone = true).canUndo)
        assertFalse(base.copy(success = false).canUndo)
        assertFalse(base.copy(undoJson = null).canUndo)
    }
}
