package com.roozyar.app.feature.profile

import androidx.compose.ui.res.stringResource
import com.roozyar.app.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roozyar.app.core.design.FieldTag
import com.roozyar.app.core.design.FormField
import com.roozyar.app.core.design.FormScreen
import com.roozyar.app.core.design.FormSection
import com.roozyar.app.core.design.RoozYarTopBar
import com.roozyar.app.core.design.SwitchRow

@Composable
fun ProfileEditScreen(onDone: () -> Unit, viewModel: ProfileEditViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(state.done) { if (state.done) onDone() }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize()) {
            RoozYarTopBar(stringResource(R.string.profile_edit_screen_01), onBack = onDone)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        return
    }

    val p = state.profile
    FormScreen(
        title = stringResource(R.string.profile_edit_screen_01),
        onBack = onDone,
        primaryLabel = stringResource(R.string.task_edit_04),
        onPrimary = viewModel::save,
        primaryEnabled = !state.isSaving,
    ) {
        FormSection(stringResource(R.string.profile_edit_screen_02), Icons.Outlined.Person) {
            FormField(
                value = p.displayName,
                onValueChange = viewModel::onName,
                label = stringResource(R.string.profile_edit_screen_03),
                tag = FieldTag.Optional,
                placeholder = stringResource(R.string.profile_edit_screen_04),
                leadingIcon = Icons.Outlined.Person,
                helper = stringResource(R.string.profile_edit_screen_05),
                maxChars = 40,
            )
            FormField(
                value = p.bio,
                onValueChange = viewModel::onBio,
                label = stringResource(R.string.profile_edit_screen_06),
                tag = FieldTag.Optional,
                placeholder = stringResource(R.string.profile_edit_screen_07),
                leadingIcon = Icons.Outlined.Info,
                singleLine = false,
                minLines = 3,
                maxChars = 160,
                helper = stringResource(R.string.profile_edit_screen_08),
            )
        }

        FormSection(stringResource(R.string.profile_edit_screen_09), Icons.Outlined.Email) {
            FormField(
                value = p.email,
                onValueChange = viewModel::onEmail,
                label = stringResource(R.string.profile_edit_screen_10),
                tag = FieldTag.Optional,
                placeholder = "name@example.com",
                leadingIcon = Icons.Outlined.Email,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            SwitchRow(stringResource(R.string.profile_edit_screen_11), p.showEmail, viewModel::onShowEmail)
            FormField(
                value = p.phone,
                onValueChange = viewModel::onPhone,
                label = stringResource(R.string.profile_edit_screen_12),
                tag = FieldTag.Optional,
                placeholder = "09xxxxxxxxx",
                leadingIcon = Icons.Outlined.Phone,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            SwitchRow(stringResource(R.string.profile_edit_screen_13), p.showPhone, viewModel::onShowPhone)
            Text(
                stringResource(R.string.profile_edit_screen_14),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }

        state.error?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodyMedium) }
    }
}
