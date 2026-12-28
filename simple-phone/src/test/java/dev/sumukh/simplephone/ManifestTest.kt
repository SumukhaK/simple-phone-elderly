package dev.sumukh.simplephone

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManifestTest {
    private val manifest: String by lazy { File("src/main/AndroidManifest.xml").readText() }

    @Test
    fun manifestQueriesLauncherIntent() {
        assertTrue(manifest.contains("<queries>"))
        assertTrue(manifest.contains("android.intent.action.MAIN"))
        assertTrue(manifest.contains("android.intent.category.LAUNCHER"))
    }

    @Test
    fun manifestDoesNotRequestQueryAllPackages() {
        assertFalse(manifest.contains("QUERY_ALL_PACKAGES"))
    }
}
