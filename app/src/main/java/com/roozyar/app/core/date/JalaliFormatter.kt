package com.roozyar.app.core.date

import androidx.compose.ui.res.stringResource
import com.roozyar.app.R

import com.roozyar.app.core.common.toPersianDigits
import java.time.DayOfWeek

object JalaliFormatter {
    private val monthNames = listOf(
        stringResource(R.string.jalali_formatter_01), stringResource(R.string.jalali_formatter_02), stringResource(R.string.jalali_formatter_03), stringResource(R.string.jalali_formatter_04), stringResource(R.string.jalali_formatter_05), stringResource(R.string.jalali_formatter_06),
        stringResource(R.string.jalali_formatter_07), stringResource(R.string.jalali_formatter_08), stringResource(R.string.jalali_formatter_09), stringResource(R.string.jalali_formatter_10), stringResource(R.string.jalali_formatter_11), stringResource(R.string.jalali_formatter_12),
    )

    fun monthName(month: Int): String = monthNames[month - 1]

    fun weekdayName(day: DayOfWeek): String = when (day) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یکشنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنجشنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    /** e.g. «چهارشنبه، ۲۰ آبان ۱۴۰۵» */
    fun full(date: JalaliDate): String =
        "${weekdayName(date.dayOfWeek)}، ${date.day.toPersianDigits()} ${monthName(date.month)} ${date.year.toPersianDigits()}"
}
