package com.roozyar.app.domain.model



import androidx.annotation.StringRes
import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import java.time.Instant

enum class TimelineType(@StringRes val labelRes: Int) {
    TASK(R.string.enum_label_22),
    GOAL(R.string.enum_label_23),
    JOURNAL(R.string.journal_screen_01),
    FOCUS(R.string.focus_screen_01),
    ACHIEVEMENT(R.string.enum_label_24),
    EVENT(R.string.enum_label_25),;
    val label: String get() = AppStrings.get(labelRes)
}

data class TimelineItem(val type: TimelineType, val at: Instant, val title: String, val subtitle: String? = null)

/**
 * A newest-first history built only from stored data. Completed tasks are dated by their last update, so editing
 * a finished task moves it on the timeline. Drafts, focus sessions under a minute and future events are left out.
 */
fun buildTimeline(
    tasks: List<Task>,
    goals: List<Goal>,
    journal: List<JournalEntry>,
    sessions: List<FocusSession>,
    unlocked: Map<String, Instant>,
    events: List<Event>,
    now: Instant,
): List<TimelineItem> {
    val items = mutableListOf<TimelineItem>()
    tasks.filter { it.status == TaskStatus.DONE }.forEach { items += TimelineItem(TimelineType.TASK, it.updatedAt, AppStrings.get(R.string.msg_030), it.title) }
    goals.forEach { g ->
        items += TimelineItem(TimelineType.GOAL, g.createdAt, AppStrings.get(R.string.msg_031), g.title)
        val done = g.completedAt
        if (g.completed && done != null) items += TimelineItem(TimelineType.GOAL, done, AppStrings.get(R.string.msg_032), g.title)
    }
    journal.filter { !it.isDraft }.forEach { items += TimelineItem(TimelineType.JOURNAL, it.createdAt, AppStrings.get(R.string.journal_screen_05), it.displayTitle.ifBlank { null }) }
    sessions.filter { it.actualMinutes >= 1 }.forEach { items += TimelineItem(TimelineType.FOCUS, it.startedAt, AppStrings.get(R.string.msg_033), AppStrings.get(R.string.msg_034, it.actualMinutes)) }
    val titles = AchievementCatalog.all.associate { it.code to it.title }
    unlocked.forEach { (code, at) -> titles[code]?.let { items += TimelineItem(TimelineType.ACHIEVEMENT, at, AppStrings.get(R.string.msg_035), it) } }
    events.filter { !it.start.isAfter(now) }.forEach { items += TimelineItem(TimelineType.EVENT, it.start, AppStrings.get(R.string.enum_label_25), it.title) }
    return items.sortedByDescending { it.at }
}
