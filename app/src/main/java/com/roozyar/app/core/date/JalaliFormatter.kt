package com.roozyar.app.core.date

import com.roozyar.app.R
import com.roozyar.app.core.locale.AppStrings

import com.roozyar.app.core.common.toPersianDigits
import java.time.DayOfWeek

object JalaliFormatter {
    private val monthKeys = intArrayOf(
        R.string.jalali_formatter_01, R.string.jalali_formatter_02, R.string.jalali_formatter_03,
        R.string.jalali_formatter_04, R.string.jalali_formatter_05, R.string.jalali_formatter_06,
        R.string.jalali_formatter_07, R.string.jalali_formatter_08, R.string.jalali_formatter_09,
        R.string.jalali_formatter_10, R.string.jalali_formatter_11, R.string.jalali_formatter_12,
    )

    fun monthName(month: Int): String = AppStrings.get(monthKeys[month - 1])

    fun weekdayName(day: DayOfWeek): String = when (day) {
        DayOfWeek.SATURDAY -> AppStrings.get(R.string.weekday_sat)
        DayOfWeek.SUNDAY -> AppStrings.get(R.string.weekday_sun)
        DayOfWeek.MONDAY -> AppStrings.get(R.string.weekday_mon)
        DayOfWeek.TUESDAY -> AppStrings.get(R.string.weekday_tue)
        DayOfWeek.WEDNESDAY -> AppStrings.get(R.string.weekday_wed)
        DayOfWeek.THURSDAY -> AppStrings.get(R.string.weekday_thu)
        DayOfWeek.FRIDAY -> AppStrings.get(R.string.weekday_fri)
    }

    /** e.g. «چهارشنبه، ۲۰ آبان ۱۴۰۵» */
    fun full(date: JalaliDate): String =
        "${weekdayName(date.dayOfWeek)}${AppStrings.get(R.string.date_separator)} ${date.day.toPersianDigits()} ${monthName(date.month)} ${date.year.toPersianDigits()}"
}
