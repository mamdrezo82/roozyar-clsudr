package com.roozyar.app.domain.ai.cloud

import com.roozyar.app.domain.model.Goal
import com.roozyar.app.domain.model.GoalCategory
import com.roozyar.app.domain.model.Habit
import com.roozyar.app.domain.model.Task
import com.roozyar.app.domain.model.TaskCategory
import com.roozyar.app.domain.model.TaskPriority
import com.roozyar.app.domain.model.TaskRepeat
import com.roozyar.app.domain.model.TaskStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

/** A plan suggested by the cloud assistant. It is only a proposal: nothing exists until the user approves items. */
data class ProposedGoal(val title: String, val description: String, val category: GoalCategory, val deadline: LocalDate?)

data class ProposedHabit(
    val title: String,
    val icon: String,
    val weekdays: Set<DayOfWeek>,
    val targetCount: Int,
    val unit: String,
    val reminderMinuteOfDay: Int?,
)

data class ProposedTask(
    val title: String,
    val description: String,
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val estimateMinutes: Int?,
    val priority: TaskPriority,
    val category: TaskCategory,
    val repeat: TaskRepeat,
    val goalIndex: Int?,
)

data class ProposedPlan(
    val summary: String,
    val goals: List<ProposedGoal>,
    val habits: List<ProposedHabit>,
    val tasks: List<ProposedTask>,
    val questions: List<String>,
) {
    val isEmpty get() = goals.isEmpty() && habits.isEmpty() && tasks.isEmpty()
}

private inline fun <reified E : Enum<E>> enumOr(name: String, fallback: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: fallback

private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key, "").trim()

private fun JSONObject.dateOrNull(key: String): LocalDate? =
    text(key).takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private fun JSONObject.timeOrNull(key: String): LocalTime? =
    text(key).takeIf { it.isNotEmpty() }?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

private fun JSONObject.intOrNull(key: String): Int? = if (isNull(key) || !has(key)) null else optInt(key)

private fun <T> JSONArray?.mapObjects(block: (JSONObject) -> T?): List<T> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it)?.let(block) }

/** Reads the server response `{"plan": {...}}`. The server already validates; this stays defensive anyway. */
fun parseProposedPlan(responseText: String): ProposedPlan? = runCatching {
    val p = JSONObject(responseText).getJSONObject("plan")
    val goals = p.optJSONArray("goals").mapObjects { g ->
        g.text("title").takeIf { it.isNotEmpty() }?.let {
            ProposedGoal(it, g.text("description"), enumOr(g.text("category"), GoalCategory.PERSONAL), g.dateOrNull("deadline"))
        }
    }
    val habits = p.optJSONArray("habits").mapObjects { h ->
        h.text("title").takeIf { it.isNotEmpty() }?.let {
            val days = h.optJSONArray("weekdays")?.let { a -> (0 until a.length()).mapNotNull { i -> runCatching { DayOfWeek.valueOf(a.getString(i)) }.getOrNull() } }
                .orEmpty().toSet().ifEmpty { DayOfWeek.entries.toSet() }
            val time = h.timeOrNull("reminderTime")
            ProposedHabit(it, h.text("icon").ifEmpty { "✅" }, days, (h.intOrNull("targetCount") ?: 1).coerceIn(1, 50), h.text("unit"), time?.let { t -> t.hour * 60 + t.minute })
        }
    }
    val tasks = p.optJSONArray("tasks").mapObjects { t ->
        t.text("title").takeIf { it.isNotEmpty() }?.let {
            val date = t.dateOrNull("dueDate")
            val goalIndex = t.intOrNull("goalIndex")?.takeIf { gi -> gi in goals.indices }
            ProposedTask(
                it, t.text("description"), date, if (date != null) t.timeOrNull("dueTime") else null, t.intOrNull("estimateMinutes"),
                enumOr(t.text("priority"), TaskPriority.NORMAL), enumOr(t.text("category"), TaskCategory.NONE),
                if (date != null) enumOr(t.text("repeat"), TaskRepeat.NONE) else TaskRepeat.NONE, goalIndex,
            )
        }
    }
    val questions = p.optJSONArray("questions")?.let { a -> (0 until a.length()).map { i -> a.optString(i).trim() }.filter { q -> q.isNotEmpty() } }.orEmpty()
    ProposedPlan(p.text("summary"), goals, habits, tasks, questions).takeUnless { it.isEmpty }
}.getOrNull()

fun ProposedGoal.toGoal(now: Instant) =
    Goal(0, title, description, category, TaskPriority.NORMAL, deadline, false, null, now)

fun ProposedHabit.toHabit(now: Instant) =
    Habit(0, title, icon, weekdays, targetCount, unit, now, reminderMinuteOfDay)

fun ProposedTask.toTask(zone: ZoneId, now: Instant, goalId: Long?): Task {
    val due = dueDate?.atTime(dueTime ?: LocalTime.MIDNIGHT)?.atZone(zone)?.toInstant()
    return Task(
        id = 0, title = title, description = description, dueAt = due, dueHasTime = dueDate != null && dueTime != null,
        priority = priority, status = TaskStatus.OPEN, categoryId = null, goalId = goalId, createdAt = now, updatedAt = now,
        category = category, reminderMinutesBefore = null, estimateMinutes = estimateMinutes, repeat = repeat,
    )
}
