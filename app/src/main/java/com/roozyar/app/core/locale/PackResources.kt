package com.roozyar.app.core.locale

import android.content.res.Resources
import java.util.Locale

/**
 * Resources that read texts from a downloaded language pack first, then fall back to [fallback]
 * (English). Everything else (colors, fonts, dimensions) comes from the normal resources.
 */
@Suppress("DEPRECATION")
class PackResources(
    base: Resources,
    private val pack: Map<String, String>,
    private val fallback: Resources,
    private val locale: Locale,
) : Resources(base.assets, base.displayMetrics, base.configuration) {

    private fun key(id: Int): String? = runCatching { getResourceEntryName(id) }.getOrNull()

    private fun lookup(id: Int): String? {
        val k = key(id) ?: return null
        return pack[k]
    }

    override fun getString(id: Int): String = lookup(id) ?: fallbackString(id) ?: super.getString(id)

    override fun getString(id: Int, vararg formatArgs: Any?): String {
        val raw = lookup(id) ?: fallbackString(id) ?: return super.getString(id, *formatArgs)
        return runCatching { String.format(locale, raw, *formatArgs) }.getOrDefault(raw)
    }

    override fun getText(id: Int): CharSequence = lookup(id) ?: fallbackString(id) ?: super.getText(id)

    private fun fallbackString(id: Int): String? = runCatching { fallback.getString(id) }.getOrNull()
}
