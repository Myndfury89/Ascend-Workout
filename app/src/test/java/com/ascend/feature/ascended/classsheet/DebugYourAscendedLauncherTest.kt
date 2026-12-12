package com.ascend.feature.ascended.classsheet

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Release-safety guard for the debug-only launcher (D-PR7-2, Option A). The release build is made of
 * the `main` + `release` source sets only (never `debug`), so if neither of those references
 * [com.ascend.debug.YourAscendedDebugActivity] — in a manifest or in Kotlin — the release build has
 * no launcher entry point for it. The debug source set must, conversely, declare it.
 *
 * Working directory for unit tests is the `app/` module root.
 */
class DebugYourAscendedLauncherTest {
    private val launcher = "YourAscendedDebugActivity"

    private fun sourceSet(name: String) = File("src/$name")

    private fun textFilesIn(dir: File): List<File> =
        if (dir.exists()) {
            dir.walk().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.toList()
        } else {
            emptyList()
        }

    @Test
    fun `the release-bound source sets never reference the debug launcher`() {
        // main + release compose the release variant; debug is excluded from it.
        val releaseBound = textFilesIn(sourceSet("main")) + textFilesIn(sourceSet("release"))
        assertTrue("expected main source files to scan", releaseBound.isNotEmpty())
        releaseBound.forEach { file ->
            assertFalse(
                "${file.path} references $launcher — it must stay debug-only so release has no launcher for it",
                file.readText().contains(launcher),
            )
        }
    }

    @Test
    fun `the main manifest has no launcher entry point for the debug activity`() {
        val mainManifest = File("src/main/AndroidManifest.xml")
        assertTrue("main manifest should exist", mainManifest.exists())
        assertFalse(mainManifest.readText().contains(launcher))
    }

    @Test
    fun `the debug source set declares the launcher`() {
        val debugManifest = File("src/debug/AndroidManifest.xml")
        val debugActivity = File("src/debug/java/com/ascend/debug/$launcher.kt")
        assertTrue("debug activity source should exist", debugActivity.exists())
        assertTrue("debug manifest should register the launcher", debugManifest.readText().contains(launcher))
    }
}
