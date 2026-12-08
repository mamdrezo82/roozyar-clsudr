package com.roozyar.app.feature.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roozyar.app.data.ai.CloudPlanClient
import com.roozyar.app.domain.ai.cloud.CreatePlanUseCase
import com.roozyar.app.domain.ai.cloud.PlanSelection
import com.roozyar.app.domain.ai.cloud.ProposedPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AiPlanError { RATE_LIMITED, UNAVAILABLE, OFFLINE, INVALID, CREATE_FAILED }

data class AiPlanUiState(
    val input: String = "",
    val consent: Boolean = false,
    val askConsent: Boolean = false,
    val loading: Boolean = false,
    val plan: ProposedPlan? = null,
    val goals: Set<Int> = emptySet(),
    val habits: Set<Int> = emptySet(),
    val tasks: Set<Int> = emptySet(),
    val creating: Boolean = false,
    val created: CreatePlanUseCase.Result? = null,
    val error: AiPlanError? = null,
) {
    val selectedCount get() = goals.size + habits.size + tasks.size
    val canSubmit get() = input.isNotBlank() && !loading
}

@HiltViewModel
class AiPlanViewModel @Inject constructor(
    private val client: CloudPlanClient,
    private val createPlan: CreatePlanUseCase,
) : ViewModel() {
    private val _ui = MutableStateFlow(AiPlanUiState(consent = client.hasConsent()))
    val uiState: StateFlow<AiPlanUiState> = _ui.asStateFlow()

    fun onInput(v: String) = _ui.update { it.copy(input = v.take(CloudPlanClient.MAX_MESSAGE), error = null) }

    fun submit() {
        val s = _ui.value
        if (!s.canSubmit) return
        if (!client.hasConsent()) { _ui.update { it.copy(consent = false, askConsent = true) }; return }
        _ui.update { it.copy(loading = true, error = null, plan = null) }
        viewModelScope.launch {
            when (val r = client.requestPlan(s.input)) {
                is CloudPlanClient.Outcome.Ok -> _ui.update {
                    it.copy(
                        loading = false, plan = r.plan,
                        goals = r.plan.goals.indices.toSet(), habits = r.plan.habits.indices.toSet(), tasks = r.plan.tasks.indices.toSet(),
                    )
                }
                CloudPlanClient.Outcome.RateLimited -> fail(AiPlanError.RATE_LIMITED)
                CloudPlanClient.Outcome.Offline -> fail(AiPlanError.OFFLINE)
                CloudPlanClient.Outcome.Invalid -> fail(AiPlanError.INVALID)
                CloudPlanClient.Outcome.Unavailable -> fail(AiPlanError.UNAVAILABLE)
            }
        }
    }

    private fun fail(e: AiPlanError) = _ui.update { it.copy(loading = false, error = e) }

    fun answerConsent(accepted: Boolean) {
        if (accepted) {
            client.setConsent(true)
            _ui.update { it.copy(consent = true, askConsent = false) }
            submit()
        } else {
            _ui.update { it.copy(askConsent = false) }
        }
    }

    fun toggleGoal(i: Int) = _ui.update { it.copy(goals = it.goals.toggle(i)) }
    fun toggleHabit(i: Int) = _ui.update { it.copy(habits = it.habits.toggle(i)) }
    fun toggleTask(i: Int) = _ui.update { it.copy(tasks = it.tasks.toggle(i)) }

    /** Back to the text box, keeping what the user wrote so they can answer the assistant's questions. */
    fun editRequest() = _ui.update { it.copy(plan = null, error = null) }

    fun create() {
        val s = _ui.value
        val plan = s.plan ?: return
        if (s.creating || s.selectedCount == 0) return
        _ui.update { it.copy(creating = true, error = null) }
        viewModelScope.launch {
            runCatching { createPlan(plan, PlanSelection(s.goals, s.habits, s.tasks)) }
                .onSuccess { r -> _ui.update { it.copy(creating = false, created = r) } }
                .onFailure { _ui.update { it.copy(creating = false, error = AiPlanError.CREATE_FAILED) } }
        }
    }

    private fun Set<Int>.toggle(i: Int) = if (i in this) this - i else this + i
}
