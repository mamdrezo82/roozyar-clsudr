package com.roozyar.app.core.locale

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Languages the app is translated into. Add a code here together with a values-<code> folder. */
data class AppLanguage(val code: String, val nativeName: String)

object AppLocale {
    val supported = listOf(
        AppLanguage("fa", "فارسی"),
        AppLanguage("en", "English"),
        AppLanguage("ar", "العربية"),
    )

    private const val PREFS = "roozyar_locale"
    private const val KEY = "language"
    const val DEFAULT = "fa"

    /** Language code of the most recently applied locale; read by digit formatting. */
    @Volatile var currentCode: String = DEFAULT

    /** "auto", "jalali", "gregorian" or "hijri". */
    @Volatile var calendarChoice: String = "auto"

    fun saveCalendar(context: Context, choice: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("calendar", choice).apply()
        calendarChoice = choice
    }

    fun loadCalendar(context: Context) {
        calendarChoice = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("calendar", "auto") ?: "auto"
    }

    fun saved(context: Context): String {
        val code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return if (supported.any { it.code == code }) code!! else DEFAULT
    }

    fun save(context: Context, code: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code).apply()
        currentCode = code
    }

    /** Wraps a context so resources and layout direction follow the chosen language. */
    fun wrap(base: Context): Context {
        val code = saved(base)
        currentCode = code
        loadCalendar(base)
        val locale = Locale.forLanguageTag(code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
