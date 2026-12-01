package com.roozyar.app.domain.model

import androidx.annotation.StringRes
import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import java.time.Instant

enum class TaskPriority(val level: Int) {
    CRITICAL(1), IMPORTANT(2), NORMAL(3);

    companion object {
        fun fromLevel(level: Int): TaskPriority = entries.firstOrNull { it.level == level } ?: NORMAL
    }
}

enum class TaskStatus {
    OPEN, DONE, ARCHIVED;

    companion object {
        fun fromName(name: String): TaskStatus = entries.firstOrNull { it.name == name } ?: OPEN
    }
}

enum class TaskRepeat(@StringRes val labelRes: Int) {
    NONE(R.string.enum_label_26),
    DAILY(R.string.enum_label_27),
    WEEKLY(R.string.enum_label_28),
    MONTHLY(R.string.enum_label_29);
    val label: String get() = AppStrings.get(labelRes)

    companion object {
        fun fromName(name: String): TaskRepeat = entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class TaskCategory(@StringRes val labelRes: Int) {
    NONE(R.string.enum_label_30),
    WORK(R.string.enum_label_19),
    STUDY(R.string.enum_label_31),
    PERSONAL(R.string.enum_label_20),
    HEALTH(R.string.enum_label_11);
    val label: String get() = AppStrings.get(labelRes)

    companion object {
        fun fromName(name: String): TaskCategory = entries.firstOrNull { it.name == name } ?: NONE
    }
}

data class Task(
    val id: Long,
    val title: String,
    val description: String,
    val dueAt: Instant?,
    val dueHasTime: Boolean,
    val priority: TaskPriority,
    val status: TaskStatus,
    val categoryId: Long?,
    val goalId: Long?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val category: TaskCategory = TaskCategory.NONE,
    val reminderMinutesBefore: Int? = null,
    val estimateMinutes: Int? = null,
    val repeat: TaskRepeat = TaskRepeat.NONE,
    val completedAt: Instant? = null,
)
