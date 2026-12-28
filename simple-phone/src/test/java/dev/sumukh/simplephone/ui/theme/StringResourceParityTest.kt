package dev.sumukh.simplephone.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StringResourceParityTest {
    private fun keys(path: String): List<String> {
        val file = File(path)
        assertTrue("Missing string resource file: ${file.absolutePath}", file.exists())
        return Regex("<string name=\"([^\"]+)\"").findAll(file.readText()).map { it.groupValues[1] }.toList()
    }

    private fun values(path: String): Map<String, String> {
        val file = File(path)
        assertTrue("Missing string resource file: ${file.absolutePath}", file.exists())
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>")
            .findAll(file.readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun englishAndKannadaHaveSameKeys() {
        val en = keys("src/main/res/values/strings.xml")
        val kn = keys("src/main/res/values-kn/strings.xml")
        assertEquals("Duplicate English string keys", en.size, en.toSet().size)
        assertEquals("Duplicate Kannada string keys", kn.size, kn.toSet().size)
        assertEquals("Missing Kannada translations", emptyList<String>(), (en.toSet() - kn.toSet()).sorted())
        assertEquals("Extra Kannada translations", emptyList<String>(), (kn.toSet() - en.toSet()).sorted())
    }

    @Test
    fun noStringValueIsBlank() {
        val en = values("src/main/res/values/strings.xml")
        val kn = values("src/main/res/values-kn/strings.xml")
        assertTrue("Blank English strings: ${en.filterValues { it.isBlank() }.keys}", en.values.none { it.isBlank() })
        assertTrue("Blank Kannada strings: ${kn.filterValues { it.isBlank() }.keys}", kn.values.none { it.isBlank() })
    }
}
