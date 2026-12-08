package com.roozyar.app.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roozyar.app.R
import com.roozyar.app.core.design.RoozYarCard
import com.roozyar.app.core.design.RoozYarTopBar
import com.roozyar.app.core.date.DateText
import com.roozyar.app.core.common.toPersianDigits
import com.roozyar.app.data.ai.CloudPlanClient
import com.roozyar.app.domain.ai.cloud.ProposedTask

@Composable
fun AiPlanScreen(onBack: () -> Unit, viewModel: AiPlanViewModel = hiltViewModel()) {
    val s by viewModel.uiState.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        RoozYarTopBar(stringResource(R.string.ai_plan_title), onBack = onBack)

        val created = s.created
        val plan = s.plan
        when {
            created != null -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RoozYarCard(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.ai_plan_done, created.goals.toString().toPersianDigits(), created.habits.toString().toPersianDigits(), created.tasks.toString().toPersianDigits()),
                        Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium,
                    )
                }
                Button(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.ai_plan_close)) }
            }

            plan == null -> LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text(stringResource(R.string.ai_plan_hint), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
                item {
                    OutlinedTextField(
                        value = s.input, onValueChange = viewModel::onInput, modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.ai_plan_input_label)) },
                        minLines = 5, maxLines = 10, enabled = !s.loading,
                        supportingText = { Text("${s.input.length.toString().toPersianDigits()} / ${CloudPlanClient.MAX_MESSAGE.toString().toPersianDigits()}") },
                    )
                }
                item {
                    Button(onClick = viewModel::submit, enabled = s.canSubmit, modifier = Modifier.fillMaxWidth()) {
                        if (s.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.ai_plan_button))
                    }
                }
                if (s.loading) item { Text(stringResource(R.string.ai_plan_loading), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
                s.error?.let { e -> item { Text(errorText(e), color = scheme.error, style = MaterialTheme.typography.bodyMedium) } }
            }

            else -> LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(stringResource(R.string.ai_plan_preview_title), style = MaterialTheme.typography.titleLarge) }
                item { Text(stringResource(R.string.ai_plan_preview_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
                if (plan.summary.isNotBlank()) item { RoozYarCard(Modifier.fillMaxWidth()) { Text(plan.summary, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium) } }

                if (plan.goals.isNotEmpty()) item { SectionTitle(stringResource(R.string.ai_plan_goals)) }
                plan.goals.forEachIndexed { i, g ->
                    item(key = "g$i") {
                        PickRow(g.title, listOfNotNull(g.category.label, g.deadline?.let { DateText.dayMonthYear(it) }).joinToString(" • "), i in s.goals) { viewModel.toggleGoal(i) }
                    }
                }
                if (plan.habits.isNotEmpty()) item { SectionTitle(stringResource(R.string.ai_plan_habits)) }
                plan.habits.forEachIndexed { i, h ->
                    item(key = "h$i") {
                        PickRow("${h.icon} ${h.title}", "${h.targetCount.toString().toPersianDigits()} ${h.unit}".trim(), i in s.habits) { viewModel.toggleHabit(i) }
                    }
                }
                if (plan.tasks.isNotEmpty()) item { SectionTitle(stringResource(R.string.ai_plan_tasks)) }
                plan.tasks.forEachIndexed { i, t ->
                    item(key = "t$i") { PickRow(t.title, taskSubtitle(t), i in s.tasks) { viewModel.toggleTask(i) } }
                }
                if (plan.questions.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.ai_plan_questions)) }
                    item {
                        RoozYarCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                plan.questions.forEach { q -> Text("• $q", style = MaterialTheme.typography.bodyMedium) }
                                Text(stringResource(R.string.ai_plan_questions_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                s.error?.let { e -> item { Text(errorText(e), color = scheme.error, style = MaterialTheme.typography.bodyMedium) } }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(Modifier.height(4.dp))
                        Button(onClick = viewModel::create, enabled = s.selectedCount > 0 && !s.creating, modifier = Modifier.fillMaxWidth()) {
                            if (s.creating) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.ai_plan_create, s.selectedCount.toString().toPersianDigits()))
                        }
                        OutlinedButton(onClick = viewModel::editRequest, enabled = !s.creating, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ai_plan_retry)) }
                    }
                }
            }
        }
    }

    if (s.askConsent) {
        AlertDialog(
            onDismissRequest = { viewModel.answerConsent(false) },
            title = { Text(stringResource(R.string.ai_plan_consent_title)) },
            text = { Text(stringResource(R.string.ai_plan_consent_body)) },
            confirmButton = { TextButton(onClick = { viewModel.answerConsent(true) }) { Text(stringResource(R.string.ai_plan_consent_ok)) } },
            dismissButton = { TextButton(onClick = { viewModel.answerConsent(false) }) { Text(stringResource(R.string.ai_plan_consent_cancel)) } },
        )
    }
}

@Composable
private fun errorText(e: AiPlanError): String = stringResource(
    when (e) {
        AiPlanError.RATE_LIMITED -> R.string.ai_plan_err_rate
        AiPlanError.UNAVAILABLE -> R.string.ai_plan_err_unavailable
        AiPlanError.OFFLINE -> R.string.ai_plan_err_offline
        AiPlanError.INVALID -> R.string.ai_plan_err_invalid
        AiPlanError.CREATE_FAILED -> R.string.ai_plan_err_create
    },
)

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun PickRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    RoozYarCard(Modifier.fillMaxWidth(), onClick = onToggle) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun taskSubtitle(t: ProposedTask): String {
    val parts = mutableListOf<String>()
    t.dueDate?.let { d ->
        val time = t.dueTime?.let { " ${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}".toPersianDigits() }.orEmpty()
        parts += DateText.dayMonth(d) + time
    }
    t.estimateMinutes?.let { parts += stringResource(R.string.msg_034, it.toString().toPersianDigits()) }
    parts += t.category.label
    return parts.joinToString(" • ")
}
