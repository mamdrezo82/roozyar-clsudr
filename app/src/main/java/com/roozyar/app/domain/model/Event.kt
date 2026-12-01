package com.roozyar.app.domain.model

import androidx.annotation.StringRes
import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class EventCategory(@StringRes val labelRes: Int) {
    WORK(R.string.enum_label_19),
    PERSONAL(R.string.enum_label_20),
    STUDY(R.string.enum_label_21),
    HEALTH(R.string.enum_label_11);
    val label: String get() = AppStrings.get(labelRes)

    companion object {
        fun fromName(name: String): EventCategory = entries.firstOrNull { it.name == name } ?: PERSONAL
    }
}

/** [hasTime] false means an all-day event; [end] is only meaningful when [hasTime] is true. */
data class Event(
    val id: Long,
    val title: String,
    val start: Instant,
    val end: Instant?,
    val hasTime: Boolean,
    val category: EventCategory,
    val location: String,
) {
    fun date(zone: ZoneId): LocalDate = start.atZone(zone).toLocalDate()
}
