package com.roozyar.app.widget

import com.roozyar.app.core.date.DateText

import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import com.roozyar.app.core.common.toPersianDigits
import com.roozyar.app.core.date.JalaliFormatter
import com.roozyar.app.core.date.toJalali
import com.roozyar.app.domain.model.Habit
import com.roozyar.app.domain.model.HabitLog
import com.roozyar.app.domain.model.Task
import com.roozyar.app.feature.dashboard.habitsToday
import com.roozyar.app.feature.dashboard.summarizeToday
import com.roozyar.app.feature.habits.buildHabitCards
import java.time.Instant
import java.time.ZoneId

const val WIDGET_MAX_TASKS = 4

data class WidgetData(
    val dateLabel: String,
    val tasksLine: String,
    val tasks: List<String>,
    val moreCount: Int,
    val habitsLine: String?,
    val overdueLine: String?,
)

/** Everything the widget shows, computed from stored data so the widget never shows made-up values. */
fun buildWidgetData(tasks: List<Task>, habits: List<Habit>, logs: List<HabitLog>, now: Instant, zone: ZoneId): WidgetData {
    val today = now.atZone(zone).toLocalDate()
    val summary = summarizeToday(tasks, now, zone)
    val habitsToday = habitsToday(buildHabitCards(habits, logs, today, zone))
    return WidgetData(
        dateLabel = DateText.full(today),
        tasksLine = if (summary.totalToday == 0) AppStrings.get(R.string.msg_204)
        else AppStrings.get(R.string.msg_205, summary.doneToday.toPersianDigits(), summary.totalToday.toPersianDigits()),
        tasks = summary.todayOpen.take(WIDGET_MAX_TASKS).map { it.title },
        moreCount = (summary.todayOpen.size - WIDGET_MAX_TASKS).coerceAtLeast(0),
        habitsLine = if (habitsToday.total == 0) null
        else AppStrings.get(R.string.msg_206, habitsToday.done.toPersianDigits(), habitsToday.total.toPersianDigits()),
        overdueLine = if (summary.overdueCount > 0) AppStrings.get(R.string.msg_118, summary.overdueCount.toPersianDigits()) else null,
    )
}
