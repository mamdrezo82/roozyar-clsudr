package com.roozyar.app.feature.goals

import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import com.roozyar.app.core.common.toPersianDigits
import com.roozyar.app.core.date.JalaliFormatter
import com.roozyar.app.core.date.toCalParts
import com.roozyar.app.core.date.monthName
import com.roozyar.app.domain.model.Goal
import java.time.LocalDate

fun formatDeadline(date: LocalDate): String {
    val j = date.toCalParts()
    return "${j.day.toPersianDigits()} ${j.monthName()} ${j.year.toPersianDigits()}"
}

/** «۴۰ روز مانده» / «امروز» / «۳ روز گذشته»; null without a deadline or once completed. */
fun deadlineStatus(goal: Goal, today: LocalDate): String? {
    if (goal.completed) return null
    val days = goal.daysRemaining(today) ?: return null
    return when {
        days > 0 -> AppStrings.get(R.string.msg_131, days.toInt().toPersianDigits())
        days == 0L -> AppStrings.get(R.string.msg_132)
        else -> AppStrings.get(R.string.msg_133, (-days).toInt().toPersianDigits())
    }
}
