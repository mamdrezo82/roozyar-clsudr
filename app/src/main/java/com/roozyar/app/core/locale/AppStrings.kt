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
    }

    fun get(@StringRes id: Int, vararg args: Any): String {
        resolver?.let { return it(id, args) }
        val base = appContext ?: return ""
        val ctx = AppLocale.wrap(base)
        return if (args.isEmpty()) ctx.getString(id) else ctx.getString(id, *args)
    }
}
