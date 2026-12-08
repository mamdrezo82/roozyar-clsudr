package com.roozyar.app.core.privacy

import android.content.Context

/** The user's choice about sending AI planning requests over the internet. Off until the user agrees. */
object CloudConsent {
    private const val PREFS = "roozyar_cloud"
    private const val KEY = "ai_plan_consent"

    fun isGranted(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(context: Context, granted: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, granted).apply()
    }
}
