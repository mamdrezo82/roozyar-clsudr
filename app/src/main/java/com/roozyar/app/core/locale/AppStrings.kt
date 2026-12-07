package com.roozyar.app.core.locale

import android.content.Context
import androidx.annotation.StringRes

/**
 * Resolves string resources outside Compose (view models, logic, notifications).
 * Follows the language chosen in the app, not the phone language.
 * Unit tests can install a [resolver] to avoid needing an Android context.
 */
object AppStrings {
    @Volatile private var appContext: Context? = null
    @Volatile var resolver: ((Int, Array<out Any>) -> String)? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        AppLocale.currentCode = AppLocale.saved(context.applicationContext)
        AppLocale.loadCalendar(context.applicationContext)
    }

    fun get(@StringRes id: Int, vararg args: Any): String {
        resolver?.let { return it(id, args) }
        val base = appContext ?: return JvmFallback.get(id, args)
        val ctx = AppLocale.wrapApp(base)
        return if (args.isEmpty()) ctx.getString(id) else ctx.getString(id, *args)
    }
}

/** Used only when no Android context exists (plain JVM unit tests): reads the default strings.xml. */
private object JvmFallback {
    private val byName: Map<String, String> by lazy {
        val file = java.io.File("src/main/res/values/strings.xml")
        if (!file.exists()) emptyMap()
        else Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(file.readText()).associate { it.groupValues[1] to clean(it.groupValues[2]) }
    }
    private val idToName: Map<Int, String> by lazy {
        runCatching {
            Class.forName("com.roozyar.app.R\$string").fields.associate { it.getInt(null) to it.name }
        }.getOrDefault(emptyMap())
    }

    private fun clean(v: String): String {
        var t = v
        if (t.length >= 2 && t.startsWith("\"") && t.endsWith("\"")) t = t.substring(1, t.length - 1)
        return t.replace("\\'", "'").replace("&lt;", "<").replace("&amp;", "&")
    }

    fun get(id: Int, args: Array<out Any>): String {
        val raw = byName[idToName[id]] ?: return ""
        return if (args.isEmpty()) raw.replace("%%", "%") else String.format(raw, *args)
    }
}
