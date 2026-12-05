package com.roozyar.app.i18n

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fails the build when a language is missing a text or its placeholders differ from the default (fa). */
class StringsConsistencyTest {
    private val res = File("src/main/res")
    private val entry = Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val placeholder = Regex("%\\d\\$" + "s")

    private fun load(dir: File): Map<String, String> =
        entry.findAll(File(dir, "strings.xml").readText()).associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun everyLanguageHasEveryKeyWithSamePlaceholders() {
        val base = load(File(res, "values"))
        val problems = mutableListOf<String>()
        res.listFiles { f -> f.isDirectory && Regex("""values-[a-z]{2,3}""").matches(f.name) }!!.forEach { dir ->
            val other = load(dir)
            for ((k, v) in base) {
                val t = other[k]
                if (t == null) problems += "${dir.name}: missing $k"
                else if (placeholder.findAll(v).map { it.value }.sorted().toList() !=
                    placeholder.findAll(t).map { it.value }.sorted().toList()
                ) problems += "${dir.name}: placeholders differ in $k"
            }
        }
        assertTrue("Translation problems:\n" + problems.joinToString("\n"), problems.isEmpty())
    }
}
