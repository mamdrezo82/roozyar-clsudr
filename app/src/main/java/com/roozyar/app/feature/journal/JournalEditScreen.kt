package com.roozyar.app.feature.journal

import com.roozyar.app.core.locale.AppStrings

import androidx.compose.ui.res.stringResource
import com.roozyar.app.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.roozyar.app.core.design.ChoiceChips
import com.roozyar.app.core.design.ConfirmDialog
import com.roozyar.app.core.design.FieldTag
import com.roozyar.app.core.design.FormField
import com.roozyar.app.core.design.FormScreen
import com.roozyar.app.core.design.FormSection
import com.roozyar.app.core.design.RoozYarTopBar
import com.roozyar.app.domain.model.JournalMood
import com.roozyar.app.domain.model.countWords

@Composable
fun JournalEditScreen(onDone: () -> Unit, viewModel: JournalEditViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(state.done) { if (state.done) onDone() }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize()) {
            RoozYarTopBar(if (state.isNew) stringResource(R.string.journal_edit_screen_01) else stringResource(R.string.journal_edit_screen_02), onBack = onDone)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        return
    }

    FormScreen(
        title = if (state.isNew) stringResource(R.string.journal_edit_screen_01) else stringResource(R.string.journal_edit_screen_02),
        onBack = onDone,
        primaryLabel = stringResource(R.string.journal_edit_screen_03),
        onPrimary = { viewModel.save(asDraft = false) },
        primaryEnabled = !state.isSaving,
        secondaryLabel = stringResource(R.string.journal_screen_09),
        onSecondary = { viewModel.save(asDraft = true) },
        topActions = {
            IconButton(onClick = viewModel::onStarToggle) {
                Icon(
                    if (state.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (state.starred) stringResource(R.string.journal_screen_07) else stringResource(R.string.journal_screen_08),
                    tint = if (state.starred) scheme.secondary else scheme.onSurfaceVariant,
                )
            }
            if (!state.isNew) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = AppStrings.get(R.string.journal_edit_screen_14), tint = scheme.error) }
            }
        },
    ) {
        FormSection(stringResource(R.string.journal_edit_screen_04), Icons.Outlined.Edit) {
            FormField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = stringResource(R.string.task_edit_06),
                tag = FieldTag.Optional,
                placeholder = stringResource(R.string.journal_edit_screen_05),
                maxChars = 100,
            )
            val words = countWords(state.body)
            FormField(
                value = state.body,
                onValueChange = viewModel::onBodyChange,
                label = stringResource(R.string.journal_edit_screen_06),
                placeholder = stringResource(R.string.journal_edit_screen_07),
                singleLine = false,
                minLines = 8,
                error = if (state.contentError) stringResource(R.string.journal_edit_screen_08) else null,
                helper = if (words == 0) stringResource(R.string.journal_edit_screen_09) else AppStrings.get(R.string.msg_148, words.toPersianDigits(), maxOf(1, (words + 199) / 200).toPersianDigits()),
            )
        }

        FormSection(stringResource(R.string.journal_edit_screen_10), Icons.Outlined.EmojiEmotions) {
            ChoiceChips(
                options = listOf<JournalMood?>(null) + JournalMood.entries,
                selected = state.mood,
                onSelect = viewModel::onMoodChange,
                labelOf = { if (it == null) AppStrings.get(R.string.msg_149) else "${it.emoji} ${it.label}" },
            )
        }

        FormSection(stringResource(R.string.journal_edit_screen_11), Icons.Outlined.Label) {
            FormField(
                value = state.tagsText,
                onValueChange = viewModel::onTagsChange,
                label = stringResource(R.string.journal_edit_screen_11),
                tag = FieldTag.Optional,
                placeholder = stringResource(R.string.journal_edit_screen_12),
                helper = stringResource(R.string.journal_edit_screen_13),
            )
        }

        state.error?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodyMedium) }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.journal_edit_screen_14),
            message = stringResource(R.string.journal_edit_screen_15),
            confirmLabel = stringResource(R.string.focus_screen_17),
            destructive = true,
            onConfirm = { confirmDelete = false; viewModel.delete() },
            onDismiss = { confirmDelete = false },
        )
    }
}
