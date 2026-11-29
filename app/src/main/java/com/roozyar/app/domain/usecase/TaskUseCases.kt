package com.roozyar.app.domain.usecase

import com.roozyar.app.domain.model.Task
import com.roozyar.app.domain.model.TaskEvent
import com.roozyar.app.domain.model.TaskEventType
import com.roozyar.app.domain.model.TaskStatus
import com.roozyar.app.domain.model.nextOccurrence
import com.roozyar.app.domain.reminders.ReminderScheduler
import com.roozyar.app.domain.repository.HabitRepository
import com.roozyar.app.domain.repository.TaskHistoryRepository
import com.roozyar.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Clock
import javax.inject.Inject

class ObserveTasksUseCase @Inject constructor(private val repository: TaskRepository) {
    operator fun invoke(): Flow<List<Task>> = repository.observeTasks()
}

class GetTaskUseCase @Inject constructor(private val repository: TaskRepository) {
    suspend operator fun invoke(id: Long): Task? = repository.getTask(id)
}

/** Stamps created/updated times so callers cannot forget them. */
class SaveTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
    private val clock: Clock,
    private val reminders: ReminderScheduler,
    private val history: TaskHistoryRepository,
) {
    suspend operator fun invoke(task: Task): Long {
        val now = clock.instant()
        val previous = if (task.id == 0L) null else repository.getTask(task.id)
        val stamped = if (task.id == 0L) task.copy(createdAt = now, updatedAt = now) else task.copy(updatedAt = now)
        val id = repository.saveTask(stamped)
        reminders.scheduleTask(stamped.copy(id = id))
        recordHistory(previous, stamped, id, now)
        return id
    }

    /** New task -> CREATED. An existing deadline that changed (moved or removed) -> RESCHEDULED. Setting a first deadline is not a reschedule. */
    private suspend fun recordHistory(previous: Task?, saved: Task, id: Long, now: java.time.Instant) {
        if (previous == null) {
            history.record(TaskEvent(0, id, TaskEventType.CREATED, now))
        } else if (previous.dueAt != null && previous.dueAt != saved.dueAt) {
            history.record(TaskEvent(0, id, TaskEventType.RESCHEDULED, now, fromDue = previous.dueAt, toDue = saved.dueAt))
        }
    }
}

class SetTaskStatusUseCase @Inject constructor(
    private val repository: TaskRepository,
    private val clock: Clock,
    private val reminders: ReminderScheduler,
    private val history: TaskHistoryRepository,
) {
    suspend operator fun invoke(id: Long, status: TaskStatus) {
        val now = clock.instant()
        repository.setTaskStatus(id, status, now)
        when (status) {
            TaskStatus.DONE -> history.record(TaskEvent(0, id, TaskEventType.COMPLETED, now))
            TaskStatus.OPEN -> history.record(TaskEvent(0, id, TaskEventType.REOPENED, now))
            TaskStatus.ARCHIVED -> Unit
        }
        if (status == TaskStatus.OPEN) {
            repository.getTask(id)?.let(reminders::scheduleTask)
            return
        }
        reminders.cancelTask(id)
        if (status == TaskStatus.DONE) spawnNextOccurrence(id)
    }

    /** Completing a repeating task creates its next occurrence; the finished one stays as history. */
    private suspend fun spawnNextOccurrence(id: Long) {
        val done = repository.getTask(id) ?: return
        val now = clock.instant()
        val next = nextOccurrence(done, now.atZone(clock.zone).toLocalDate(), clock.zone) ?: return
        val copy = done.copy(id = 0, dueAt = next, status = TaskStatus.OPEN, createdAt = now, updatedAt = now, completedAt = null)
        val newId = repository.saveTask(copy)
        reminders.scheduleTask(copy.copy(id = newId))
        history.record(TaskEvent(0, newId, TaskEventType.CREATED, now))
    }
}

class DeleteTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
    private val reminders: ReminderScheduler,
) {
    suspend operator fun invoke(id: Long) {
        reminders.cancelTask(id)
        repository.deleteTask(id)
    }
}

/** Re-creates every pending reminder, e.g. at app start or after a backup restore. */
class RescheduleAllRemindersUseCase @Inject constructor(
    private val tasks: TaskRepository,
    private val habits: HabitRepository,
    private val reminders: ReminderScheduler,
) {
    suspend operator fun invoke() {
        tasks.observeTasks().first().filter { it.reminderMinutesBefore != null }.forEach(reminders::scheduleTask)
        habits.observeHabits().first().filter { it.reminderMinuteOfDay != null }.forEach(reminders::scheduleHabit)
    }
}
