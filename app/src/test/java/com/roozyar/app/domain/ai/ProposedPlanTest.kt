package com.roozyar.app.domain.ai

import com.roozyar.app.domain.ai.cloud.parseProposedPlan
import com.roozyar.app.domain.ai.cloud.toGoal
import com.roozyar.app.domain.ai.cloud.toHabit
import com.roozyar.app.domain.ai.cloud.toTask
import com.roozyar.app.domain.model.GoalCategory
import com.roozyar.app.domain.model.TaskCategory
import com.roozyar.app.domain.model.TaskPriority
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProposedPlanTest {
    private val sample = """
        {"plan":{"summary":"s",
         "goals":[{"title":"Konkur","description":"","category":"ACADEMIC","deadline":"2027-06-01"}],
         "habits":[{"title":"Read","icon":"R","weekdays":["MONDAY","FRIDAY"],"targetCount":2,"unit":"h","reminderTime":"07:30"}],
         "tasks":[
           {"title":"Math","description":"","dueDate":"2026-12-09","dueTime":"18:00","estimateMinutes":60,"priority":"IMPORTANT","category":"STUDY","repeat":"NONE","goalIndex":0},
           {"title":"Loose","priority":"NORMAL","category":"NONE","goalIndex":5}],
         "questions":["q?"]}}
    """.trimIndent()

    private val zone = ZoneId.of("Asia/Tehran")
    private val now = Instant.parse("2026-12-07T10:00:00Z")

    @Test
    fun parsesGoalsHabitsTasksAndQuestions() {
        val p = parseProposedPlan(sample)!!
        assertEquals(GoalCategory.ACADEMIC, p.goals[0].category)
        assertEquals(LocalDate.of(2027, 6, 1), p.goals[0].deadline)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), p.habits[0].weekdays)
        assertEquals(7 * 60 + 30, p.habits[0].reminderMinuteOfDay)
        assertEquals(TaskPriority.IMPORTANT, p.tasks[0].priority)
        assertEquals(TaskCategory.STUDY, p.tasks[0].category)
        assertEquals(listOf("q?"), p.questions)
    }

    @Test
    fun goalIndexOutOfRangeIsDropped() {
        val p = parseProposedPlan(sample)!!
        assertEquals(0, p.tasks[0].goalIndex)
        assertNull(p.tasks[1].goalIndex)
    }

    @Test
    fun unusableResponsesGiveNull() {
        assertNull(parseProposedPlan("not json"))
        assertNull(parseProposedPlan("""{"plan":{"summary":"x","goals":[],"habits":[],"tasks":[]}}"""))
        assertNull(parseProposedPlan("""{"error":"rate_limited"}"""))
    }

    @Test
    fun mapsToDomainObjectsWithoutIds() {
        val p = parseProposedPlan(sample)!!
        val goal = p.goals[0].toGoal(now)
        assertEquals(0L, goal.id)
        assertFalse(goal.completed)
        assertEquals(60 * 7 + 30, p.habits[0].toHabit(now).reminderMinuteOfDay)

        val withTime = p.tasks[0].toTask(zone, now, goalId = 42)
        assertEquals(0L, withTime.id)
        assertEquals(42L, withTime.goalId)
        assertTrue(withTime.dueHasTime)
        assertEquals(LocalDate.of(2026, 12, 9).atTime(18, 0).atZone(zone).toInstant(), withTime.dueAt)

        val loose = p.tasks[1].toTask(zone, now, goalId = null)
        assertNull(loose.dueAt)
        assertFalse(loose.dueHasTime)
        assertNotNull(loose.createdAt)
    }
}
