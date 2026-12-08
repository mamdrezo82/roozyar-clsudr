package com.roozyar.app.data.ai

import android.content.Context
import com.roozyar.app.core.locale.AppLocale
import com.roozyar.app.core.privacy.CloudConsent
import com.roozyar.app.domain.ai.cloud.ProposedPlan
import com.roozyar.app.domain.ai.cloud.parseProposedPlan
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Asks the RoozYar server for a plan. Only the text the user typed for this request, the app language,
 * today's date and the time zone are sent. Nothing is sent unless the user has agreed ([hasConsent]).
 */
@Singleton
class CloudPlanClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    sealed interface Outcome {
        data class Ok(val plan: ProposedPlan) : Outcome
        data object RateLimited : Outcome
        data object Unavailable : Outcome
        data object Offline : Outcome
        data object Invalid : Outcome
    }

    private val prefs get() = context.getSharedPreferences("roozyar_cloud", Context.MODE_PRIVATE)

    fun hasConsent(): Boolean = CloudConsent.isGranted(context)
    fun setConsent(value: Boolean) = CloudConsent.set(context, value)

    /** A random id (not linked to any account) that lets the server count requests per install. */
    private fun installId(): String =
        prefs.getString("install_id", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("install_id", it).apply() }

    suspend fun requestPlan(message: String): Outcome = withContext(Dispatchers.IO) {
        check(hasConsent()) { "no consent" }
        try {
            val body = JSONObject()
                .put("installId", installId())
                .put("locale", AppLocale.currentCode)
                .put("today", LocalDate.now(clock).toString())
                .put("timezone", clock.zone.id)
                .put("message", message.trim().take(MAX_MESSAGE))
                .toString()
            val conn = URL(PLAN_URL).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 15_000
                conn.readTimeout = 150_000
                conn.doOutput = true
                conn.setRequestProperty("content-type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
                when {
                    code == 200 -> parseProposedPlan(text)?.let { Outcome.Ok(it) } ?: Outcome.Invalid
                    code == 429 -> Outcome.RateLimited
                    else -> Outcome.Unavailable
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: IOException) {
            Outcome.Offline
        }
    }

    companion object {
        /** Public address of the RoozYar server (no secret in it). */
        const val PLAN_URL = "https://roozyar-api.gmrp28311.workers.dev/v1/plan"
        const val MAX_MESSAGE = 1500
    }
}
