package com.roozyar.app.core.locale

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Languages that are not bundled in the app and can be downloaded on demand. */
object LangPacks {
    /** Where packs are published. Only https is accepted. */
    const val BASE_URL = "https://raw.githubusercontent.com/mamdrezo82/roozyar-clsudr/main/lang-packs/"
    private const val MAX_BYTES = 2_000_000
    private const val NAME_KEY = "_name"
    private val CODE = Regex("[a-z]{2,3}")
    private val FORMAT_SPEC = Regex("%(?:\\d\\$" + "s|%)")

    data class Remote(val code: String, val name: String)

    private fun dir(context: Context) = File(context.filesDir, "langpacks").also { it.mkdirs() }
    private fun file(context: Context, code: String) = File(dir(context), "$code.json")

    fun installed(context: Context): List<AppLanguage> =
        dir(context).listFiles { f -> f.extension == "json" }.orEmpty().mapNotNull { f ->
            runCatching { AppLanguage(f.nameWithoutExtension, JSONObject(f.readText()).getString(NAME_KEY)) }.getOrNull()
        }.sortedBy { it.code }

    fun isInstalled(context: Context, code: String) = file(context, code).exists()

    /** The texts of an installed pack (without metadata), or null. */
    fun load(context: Context, code: String): Map<String, String>? = runCatching {
        val json = JSONObject(file(context, code).readText())
        buildMap { json.keys().forEach { k -> if (k != NAME_KEY) put(k, json.getString(k)) } }
    }.getOrNull()

    fun delete(context: Context, code: String) {
        file(context, code).delete()
        AppLocale.invalidate()
    }

    private fun httpGet(url: String): String {
        require(url.startsWith("https://")) { "https only" }
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.instanceFollowRedirects = true
        try {
            check(conn.responseCode == 200) { "HTTP ${conn.responseCode}" }
            val bytes = conn.inputStream.use { it.readNBytesLimited(MAX_BYTES) }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    private fun java.io.InputStream.readNBytesLimited(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            check(out.size() <= limit) { "file too large" }
        }
        return out.toByteArray()
    }

    suspend fun fetchIndex(): Result<List<Remote>> = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONObject(httpGet(BASE_URL + "index.json")).getJSONArray("languages")
            (0 until arr.length()).map { arr.getJSONObject(it) }
                .map { Remote(it.getString("code"), it.getString("name")) }
                .filter { CODE.matches(it.code) }
        }
    }

    suspend fun download(context: Context, code: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(CODE.matches(code)) { "bad code" }
            val json = JSONObject(httpGet("$BASE_URL$code.json"))
            val name = json.getString(NAME_KEY)
            val ref = AppLocale.bundledContext(context, "fa").resources
            val clean = JSONObject().put(NAME_KEY, name)
            var total = 0
            var kept = 0
            json.keys().forEach { k ->
                if (k == NAME_KEY) return@forEach
                total++
                val id = ref.getIdentifier(k, "string", context.packageName)
                if (id == 0) return@forEach                              // unknown keys are ignored
                val v = json.getString(k)
                if (v.length > 2000 || !sameFormat(ref.getString(id), v)) return@forEach
                clean.put(k, v); kept++
            }
            check(kept >= 100 && kept * 10 >= total * 8) { "pack incomplete" }
            val tmp = File(dir(context), "$code.tmp")
            tmp.writeText(clean.toString())
            check(tmp.renameTo(file(context, code))) { "cannot save" }
            AppLocale.invalidate()
        }
    }

    /** Same placeholders, and no other '%' sequence that could crash String.format. */
    internal fun sameFormat(expected: String, actual: String): Boolean {
        fun specs(s: String) = FORMAT_SPEC.findAll(s).map { it.value }.filter { it != "%%" }.sorted().toList()
        if (specs(expected) != specs(actual)) return false
        // A text that is never formatted (no placeholders) may contain a plain '%'.
        return specs(expected).isEmpty() || actual.replace(FORMAT_SPEC, "").none { it == '%' }
    }
}
