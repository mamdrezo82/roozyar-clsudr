package com.roozyar.app.feature.tasks

import com.roozyar.app.domain.model.Subtask
import com.roozyar.app.domain.repository.SubtaskRepository

import java.time.LocalDate

import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roozyar.app.domain.model.Task
import com.roozyar.app.domain.model.TaskCategory
import com.roozyar.app.domain.model.TaskPriority
import com.roozyar.app.domain.model.TaskRepeat
import com.roozyar.app.domain.model.TaskStatus
import com.roozyar.app.domain.repository.GoalRepository
import com.roozyar.app.domain.usecase.GetTaskUseCase
import com.roozyar.app.domain.usecase.SaveTaskUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

data class GoalOption(val id: Long, val title: String)

/** A checklist row being edited. [id] is 0 for a new row. */
data class SubtaskDraft(val id: Long = 0, val title: String = "", val done: Boolean = false)

data class TaskEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val title: String = "",
    val description: String = "",
    val priority: TaskPriority = TaskPriority.NORMAL,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val category: TaskCategory = TaskCategory.NONE,
    val reminder: Int? = null,
    val estimate: Int? = null,
    val repeat: TaskRepeat = TaskRepeat.NONE,
    val goalId: Long? = null,
    val goals: List<GoalOption> = emptyList(),
    val subtasks: List<SubtaskDraft> = emptyList(),
    val titleError: Boolean = false,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val saveError: String? = null,
    val saved: Boolean = false,
)

@HiltViewModel
class TaskEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getTask: GetTaskUseCase,
    private val saveTask: SaveTaskUseCase,
    private val goalRepository: GoalRepository,
    private val subtaskRepository: SubtaskRepository,
    private val clock: Clock,
) : ViewModel() {

    private val taskId: Long = savedStateHandle.get<Long>("taskId") ?: -1L
    private var original: Task? = null

    private val _uiState = MutableStateFlow(TaskEditUiState(isLoading = taskId > 0, isNew = taskId <= 0))
    val uiState: StateFlow<TaskEditUiState> = _uiState.asStateFlow()

    val today: LocalDate get() = clock.instant().atZone(clock.zone).toLocalDate()

    init {
        if (taskId > 0) load()
        viewModelScope.launch {
            try {
                goalRepository.observeGoals().collect { goals ->
                    _uiState.update { st -> st.copy(goals = goals.filter { !it.completed }.map { GoalOption(it.id, it.title) }) }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val task = getTask(taskId)
                if (task == null) {
                    _uiState.update { it.copy(isLoading = false, loadError = AppStrings.get(R.string.msg_184)) }
                    return@launch
                }
                original = task
                val checklist = subtaskRepository.get(taskId).map { SubtaskDraft(it.id, it.title, it.done) }
                val due = task.dueAt?.let { LocalDateTime.ofInstant(it, clock.zone) }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isNew = false,
                        title = task.title,
                        description = task.description,
                        priority = task.priority,
                        dueDate = due?.toLocalDate(),
                        dueTime = if (task.dueHasTime) due?.toLocalTime() else null,
                        goalId = task.goalId,
                        category = task.category,
                        reminder = task.reminderMinutesBefore,
                        estimate = task.estimateMinutes,
                        repeat = task.repeat,
                        subtasks = checklist,
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isLoading = false, loadError = AppStrings.get(R.string.msg_185)) }
            }
        }
    }

    fun onSubtaskAdd() = _uiState.update { it.copy(subtasks = it.subtasks + SubtaskDraft()) }

    fun onSubtaskTitle(index: Int, value: String) = _uiState.update {
        it.copy(subtasks = it.subtasks.mapIndexed { i, d -> if (i == index) d.copy(title = value.take(200)) else d })
    }

    fun onSubtaskDone(index: Int, done: Boolean) = _uiState.update {
        it.copy(subtasks = it.subtasks.mapIndexed { i, d -> if (i == index) d.copy(done = done) else d })
    }

    fun onSubtaskRemove(index: Int) = _uiState.update { it.copy(subtasks = it.subtasks.filterIndexed { i, _ -> i != index }) }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = false) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }

    fun onPriorityChange(value: TaskPriority) = _uiState.update { it.copy(priority = value) }

    fun onDueDateChange(value: LocalDate?) = _uiState.update {
        // A time without a date makes no sense, so clearing the date clears the time too.
        it.copy(dueDate = value, dueTime = if (value == null) null else it.dueTime, reminder = if (value == null) null else it.reminder, repeat = if (value == null) TaskRepeat.NONE else it.repeat)
    }

    fun onCategoryChange(value: TaskCategory) = _uiState.update { it.copy(category = value) }

    fun onRepeatChange(value: TaskRepeat) = _uiState.update { it.copy(repeat = value) }

    fun onEstimateChange(value: Int?) = _uiState.update { it.copy(estimate = value) }

    fun onReminderChange(value: Int?) = _uiState.update { it.copy(reminder = value) }

    fun onGoalChange(value: Long?) = _uiState.update { it.copy(goalId = value) }

    fun onDueTimeChange(value: LocalTime?) = _uiState.update { it.copy(dueTime = value) }

    fun save() {
        val s = _uiState.value
        if (s.isSaving) return
        if (s.title.isBlank()) {
            _uiState.update { it.copy(titleError = true) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = null) }
            try {
                val due = s.dueDate?.let { d ->
                    d.atTime(s.dueTime ?: LocalTime.MIDNIGHT).atZone(clock.zone).toInstant()
                }
                val base = original
                val now = clock.instant()
                val savedId = saveTask(
                    Task(
                        id = base?.id ?: 0L,
                        title = s.title.trim(),
                        description = s.description.trim(),
                        dueAt = due,
                        dueHasTime = s.dueDate != null && s.dueTime != null,
                        priority = s.priority,
                        status = base?.status ?: TaskStatus.OPEN,
                        categoryId = base?.categoryId,
                        goalId = s.goalId,
                        category = s.category,
                        reminderMinutesBefore = if (s.dueDate != null) s.reminder else null,
                        estimateMinutes = s.estimate,
                        repeat = if (s.dueDate != null) s.repeat else TaskRepeat.NONE,
                        createdAt = base?.createdAt ?: now,
                        updatedAt = now,
                    ),
                )
                subtaskRepository.replace(savedId, s.subtasks.map { Subtask(it.id, it.title, it.done) })
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isSaving = false, saveError = AppStrings.get(R.string.msg_106)) }
            }
        }
    }
}
