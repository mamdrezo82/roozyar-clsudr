package com.roozyar.app.domain.ai.cloud

import com.roozyar.app.domain.reminders.ReminderScheduler
import com.roozyar.app.domain.repository.GoalRepository
import com.roozyar.app.domain.repository.HabitRepository
import com.roozyar.app.domain.usecase.SaveTaskUseCase
import java.time.Clock
import javax.inject.Inject

/** Indexes (into the proposed plan lists) the user approved. */
data class PlanSelection(val goals: Set<Int>, val habits: Set<Int>, val tasks: Set<Int>)

/** Creates only what the user approved, through the same paths as the normal edit screens. */
class CreatePlanUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val habits: HabitRepository,
    private val saveTask: SaveTaskUseCase,
    private val reminders: ReminderScheduler,
    private val clock: Clock,
) {
    data class Result(val goals: Int, val habits: Int, val tasks: Int)

    suspend operator fun invoke(plan: ProposedPlan, selection: PlanSelection): Result {
        val now = clock.instant()
        val goalIds = mutableMapOf<Int, Long>()
        plan.goals.forEachIndexed { i, g ->
            if (i in selection.goals) goalIds[i] = goals.saveGoal(g.toGoal(now))
        }
        var habitCount = 0
        plan.habits.forEachIndexed { i, h ->
            if (i in selection.habits) {
                val habit = h.toHabit(now)
                val id = habits.saveHabit(habit)
                reminders.scheduleHabit(habit.copy(id = id))
                habitCount++
            }
        }
        var taskCount = 0
        plan.tasks.forEachIndexed { i, t ->
            if (i in selection.tasks) {
                saveTask(t.toTask(clock.zone, now, t.goalIndex?.let { goalIds[it] }))
                taskCount++
            }
        }
        return Result(goalIds.size, habitCount, taskCount)
    }
}
