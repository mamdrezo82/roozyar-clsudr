package com.roozyar.app.core.locale

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Languages the app is translated into. Add a code here together with a values-<code> folder. */
data class AppLanguage(val code: String, val nativeName: String)

object AppLocale {
    /** Languages built into the app (a values-<code> folder exists). */
    val bundled = listOf(
        AppLanguage("fa", "فارسی"),
        AppLanguage("en", "English"),
        AppLanguage("ar", "العربية"),
    )

    /** Bundled languages plus the ones the user downloaded. */
    fun available(context: Context): List<AppLanguage> = bundled + LangPacks.installed(context)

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
        return if (code != null && (bundled.any { it.code == code } || LangPacks.isInstalled(context, code))) code else DEFAULT
    }

    fun save(context: Context, code: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code).apply()
        currentCode = code
        invalidate()
    }

    @Volatile private var appCache: Pair<String, Context>? = null

    fun invalidate() { appCache = null }

    /** Cached [wrap] for the application context; used by code that has no Activity. */
    fun wrapApp(base: Context): Context {
        val code = saved(base)
        appCache?.let { if (it.first == code) return it.second }
        return wrap(base).also { appCache = code to it }
    }

    internal fun bundledContext(base: Context, code: String): Context {
        val locale = Locale.forLanguageTag(code)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    /** Wraps a context so resources and layout direction follow the chosen language. */
    fun wrap(base: Context): Context {
        val code = saved(base)
        currentCode = code
        loadCalendar(base)
        val locale = Locale.forLanguageTag(code)
        Locale.setDefault(locale)
        val localized = bundledContext(base, code)
        if (bundled.any { it.code == code }) return localized
        val pack = LangPacks.load(base, code) ?: return bundledContext(base, "en")
        val resources = PackResources(localized.resources, pack, bundledContext(base, "en").resources, locale)
        return object : android.content.ContextWrapper(localized) {
            override fun getResources(): android.content.res.Resources = resources
        }
    }
}
