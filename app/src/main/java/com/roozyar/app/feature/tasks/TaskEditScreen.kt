package com.roozyar.app.feature.tasks

import androidx.compose.material3.Icon

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.outlined.Close

import com.roozyar.app.core.date.DateText

import com.roozyar.app.core.locale.AppStrings

import androidx.compose.ui.res.stringResource
import com.roozyar.app.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roozyar.app.core.common.toPersianDigits
import com.roozyar.app.core.date.JalaliFormatter
import com.roozyar.app.core.design.ChoiceChips
import com.roozyar.app.core.design.FieldTag
import com.roozyar.app.core.design.FormField
import com.roozyar.app.core.design.FormScreen
import com.roozyar.app.core.design.FormSection
import com.roozyar.app.core.design.AppDatePickerDialog
import com.roozyar.app.core.design.PickerField
import com.roozyar.app.core.design.RoozYarTimePickerDialog
import com.roozyar.app.core.design.RoozYarTopBar
import com.roozyar.app.core.notifications.rememberNotificationPermissionRequest
import com.roozyar.app.domain.model.TaskCategory
import com.roozyar.app.domain.model.TaskPriority
import com.roozyar.app.domain.model.TaskRepeat
import com.roozyar.app.domain.reminders.ReminderTimes
import java.util.Locale

@Composable
fun TaskEditScreen(
    onDone: () -> Unit,
    viewModel: TaskEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val requestNotifications = rememberNotificationPermissionRequest()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    if (state.isLoading || state.loadError != null) {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
            RoozYarTopBar(if (state.isNew) stringResource(R.string.task_edit_01) else stringResource(R.string.task_edit_02), onBack = onDone)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.loadError != null) Text(state.loadError!!, color = MaterialTheme.colorScheme.error) else CircularProgressIndicator()
            }
        }
        return
    }

    FormScreen(
        title = if (state.isNew) stringResource(R.string.task_edit_01) else stringResource(R.string.task_edit_02),
        onBack = onDone,
        primaryLabel = if (state.isNew) stringResource(R.string.task_edit_03) else stringResource(R.string.task_edit_04),
        onPrimary = viewModel::save,
        primaryEnabled = !state.isSaving,
    ) {
        FormSection(stringResource(R.string.task_edit_05), Icons.Outlined.Edit) {
            FormField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = stringResource(R.string.task_edit_06),
                tag = FieldTag.Required,
                placeholder = stringResource(R.string.task_edit_07),
                leadingIcon = Icons.Outlined.Edit,
                error = if (state.titleError) stringResource(R.string.task_edit_08) else null,
                maxChars = 120,
            )
            FormField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = stringResource(R.string.task_edit_09),
                tag = FieldTag.Optional,
                placeholder = stringResource(R.string.task_edit_10),
                singleLine = false,
                minLines = 3,
                maxChars = 400,
            )
        }

        FormSection(stringResource(R.string.task_edit_11), Icons.Outlined.Category) {
            ChoiceChips(
                options = TaskPriority.entries,
                selected = state.priority,
                onSelect = viewModel::onPriorityChange,
                labelOf = { priorityLabel(it) },
                label = stringResource(R.string.task_edit_12),
            )
            ChoiceChips(
                options = TaskCategory.entries,
                selected = state.category,
                onSelect = viewModel::onCategoryChange,
                labelOf = { it.label },
                label = stringResource(R.string.task_edit_13),
            )
        }

        FormSection(stringResource(R.string.task_edit_14), Icons.Outlined.Schedule) {
            val date = state.dueDate
            PickerField(
                label = stringResource(R.string.task_edit_15),
                valueText = date?.let { DateText.dayMonthYear(it) },
                placeholder = stringResource(R.string.task_edit_16),
                icon = Icons.Outlined.CalendarMonth,
                tag = FieldTag.Optional,
                onClick = { showDatePicker = true },
                onClear = { viewModel.onDueDateChange(null) },
            )
            if (date != null) {
                val time = state.dueTime
                PickerField(
                    label = stringResource(R.string.task_edit_17),
                    valueText = time?.let { String.format(Locale.ROOT, "%02d:%02d", it.hour, it.minute).toPersianDigits() },
                    placeholder = stringResource(R.string.task_edit_18),
                    icon = Icons.Outlined.Schedule,
                    tag = FieldTag.Optional,
                    onClick = { showTimePicker = true },
                    onClear = { viewModel.onDueTimeChange(null) },
                )
                ChoiceChips(
                    options = TaskRepeat.entries,
                    selected = state.repeat,
                    onSelect = viewModel::onRepeatChange,
                    labelOf = { it.label },
                    label = stringResource(R.string.task_edit_19),
                )
                ChoiceChips(
                    options = listOf<Int?>(null) + ReminderTimes.taskOffsetsMinutes,
                    selected = state.reminder,
                    onSelect = {
                        viewModel.onReminderChange(it)
                        if (it != null) requestNotifications()
                    },
                    labelOf = { if (it == null) AppStrings.get(R.string.msg_182) else ReminderTimes.taskOffsetLabel(it) },
                    label = stringResource(R.string.task_edit_20),
                    helper = (if (time == null) stringResource(R.string.task_edit_21) else "") +
                        stringResource(R.string.task_edit_22),
                )
            }
            ChoiceChips(
                options = listOf<Int?>(null, 15, 30, 45, 60, 90, 120),
                selected = state.estimate,
                onSelect = viewModel::onEstimateChange,
                labelOf = { if (it == null) AppStrings.get(R.string.msg_183) else AppStrings.get(R.string.msg_034, it.toPersianDigits()) },
                label = stringResource(R.string.task_edit_23),
                tag = FieldTag.Optional,
                helper = stringResource(R.string.task_edit_24),
            )
        }

        if (state.goals.isNotEmpty()) {
            FormSection(stringResource(R.string.task_edit_25), Icons.Outlined.Flag) {
                ChoiceChips(
                    options = listOf<Long?>(null) + state.goals.map { it.id },
                    selected = state.goalId,
                    onSelect = viewModel::onGoalChange,
                    labelOf = { id -> if (id == null) AppStrings.get(R.string.msg_121) else state.goals.firstOrNull { it.id == id }?.title ?: "" },
                )
            }
        }

        FormSection(stringResource(R.string.checklist_title), Icons.Outlined.Flag) {
            state.subtasks.forEachIndexed { index, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = item.done, onCheckedChange = { viewModel.onSubtaskDone(index, it) })
                    androidx.compose.material3.OutlinedTextField(
                        value = item.title,
                        onValueChange = { viewModel.onSubtaskTitle(index, it) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(stringResource(R.string.checklist_item_hint)) },
                        singleLine = true,
                    )
                    androidx.compose.material3.IconButton(onClick = { viewModel.onSubtaskRemove(index) }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.checklist_remove))
                    }
                }
            }
            androidx.compose.material3.TextButton(onClick = viewModel::onSubtaskAdd) { Text(stringResource(R.string.checklist_add)) }
        }

        state.saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initial = state.dueDate,
            today = viewModel.today,
            onConfirm = { viewModel.onDueDateChange(it); showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }
    if (showTimePicker) {
        RoozYarTimePickerDialog(
            initial = state.dueTime,
            onConfirm = { viewModel.onDueTimeChange(it); showTimePicker = false },
            onDismiss = { showTimePicker = false },
        )
    }
}
