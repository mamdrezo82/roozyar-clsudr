package com.roozyar.app.core.date

import com.roozyar.app.core.common.toPersianDigits

import com.roozyar.app.R
import com.roozyar.app.core.locale.AppLocale
import com.roozyar.app.core.locale.AppStrings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.chrono.HijrahEra
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.time.temporal.WeekFields
import java.util.Locale

/** The calendar used to show months and days. Dates are always stored as [LocalDate] (Gregorian). */
enum class CalendarSystem(val code: String) {
    JALALI("jalali"), GREGORIAN("gregorian"), HIJRI("hijri");

    data class Parts(val year: Int, val month: Int, val day: Int)

    fun parts(date: LocalDate): Parts = when (this) {
        JALALI -> date.toJalali().let { Parts(it.year, it.month, it.day) }
        GREGORIAN -> Parts(date.year, date.monthValue, date.dayOfMonth)
        HIJRI -> HijrahDate.from(date).let {
            Parts(it.get(ChronoField.YEAR), it.get(ChronoField.MONTH_OF_YEAR), it.get(ChronoField.DAY_OF_MONTH))
        }
    }

    fun toLocal(year: Int, month: Int, day: Int): LocalDate = when (this) {
        JALALI -> JalaliDate(year, month, day).toLocalDate()
        GREGORIAN -> LocalDate.of(year, month, day)
        HIJRI -> LocalDate.from(HijrahChronology.INSTANCE.date(HijrahEra.AH, year, month, day))
    }

    fun monthLength(year: Int, month: Int): Int = when (this) {
        JALALI -> JalaliDate.monthLength(year, month)
        GREGORIAN -> java.time.YearMonth.of(year, month).lengthOfMonth()
        HIJRI -> HijrahChronology.INSTANCE.date(HijrahEra.AH, year, month, 1).lengthOfMonth()
    }

    fun monthName(year: Int, month: Int): String = when (this) {
        JALALI -> JalaliFormatter.monthName(month)
        GREGORIAN -> java.time.Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, locale())
        HIJRI -> runCatching {
            DateTimeFormatter.ofPattern("MMMM", locale()).withChronology(HijrahChronology.INSTANCE)
                .format(HijrahChronology.INSTANCE.date(HijrahEra.AH, year, month, 1))
        }.getOrDefault(month.toString())
    }

    fun firstDayOfWeek(): DayOfWeek = when {
        this != GREGORIAN || AppLocale.currentCode == "fa" -> DayOfWeek.SATURDAY
        else -> WeekFields.of(locale()).firstDayOfWeek
    }

    fun weekend(): Set<DayOfWeek> = when {
        this == GREGORIAN && AppLocale.currentCode == "ar" -> setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
        this == GREGORIAN && AppLocale.currentCode != "fa" -> setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        else -> setOf(DayOfWeek.FRIDAY)
    }

    /** Short weekday labels starting at [firstDayOfWeek]. */
    fun weekdayLabels(): List<String> {
        val res = mapOf(
            DayOfWeek.SATURDAY to R.string.calendar_screen_01, DayOfWeek.SUNDAY to R.string.calendar_screen_02,
            DayOfWeek.MONDAY to R.string.calendar_screen_03, DayOfWeek.TUESDAY to R.string.calendar_screen_04,
            DayOfWeek.WEDNESDAY to R.string.calendar_screen_05, DayOfWeek.THURSDAY to R.string.calendar_screen_06,
            DayOfWeek.FRIDAY to R.string.calendar_screen_07,
        )
        val first = firstDayOfWeek()
        return (0 until 7).map { AppStrings.get(res.getValue(first.plus(it.toLong()))) }
    }

    private fun locale(): Locale = Locale.forLanguageTag(AppLocale.currentCode)

    companion object {
        /** The user's choice, or the default for the current language when set to automatic. */
        fun current(): CalendarSystem {
            entries.firstOrNull { it.code == AppLocale.calendarChoice }?.let { return it }
            return if (AppLocale.currentCode == "fa") JALALI else GREGORIAN
        }
    }
}

fun LocalDate.toCalParts(): CalendarSystem.Parts = CalendarSystem.current().parts(this)

fun CalendarSystem.Parts.monthName(): String = CalendarSystem.current().monthName(year, month)

/** Date text in the active calendar and language, e.g. "20 Aban 1405" or "20 November 2026". */
object DateText {
    private fun digits(n: Int) = n.toPersianDigits()

    fun dayMonth(date: LocalDate): String = date.toCalParts().let { "${digits(it.day)} ${it.monthName()}" }

    fun dayMonthYear(date: LocalDate): String =
        date.toCalParts().let { "${digits(it.day)} ${it.monthName()} ${digits(it.year)}" }

    fun weekdayDayMonth(date: LocalDate): String =
        "${JalaliFormatter.weekdayName(date.dayOfWeek)} ${dayMonth(date)}"

    fun full(date: LocalDate): String =
        "${JalaliFormatter.weekdayName(date.dayOfWeek)}${AppStrings.get(R.string.date_separator)} ${dayMonthYear(date)}"
}
