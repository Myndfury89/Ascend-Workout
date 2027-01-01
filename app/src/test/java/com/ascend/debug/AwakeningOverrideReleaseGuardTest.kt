package com.ascend.debug

import com.ascend.core.domain.classes.AwakeningSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The awakening override must never reach a release build. Release is compiled from `main` and
 * `release` only, so nothing there may name the override, and the only production code allowed to
 * mention its source is the enum and the repository that refuses it. `ClassAwakeningDebugGuardTest`
 * covers the refusal itself. Working directory for unit tests is the `app/` module root.
 */
class AwakeningOverrideReleaseGuardTest {
    private fun sources(vararg sets: String): List<File> =
        sets.flatMap { set ->
            File("src/$set").walk().filter { it.isFile && it.extension in setOf("kt", "xml") }.toList()
        }

    @Test
    fun `release-bound sources never reference the override screen`() {
        val releaseBound = sources("main", "release")
        assertTrue("expected main sources to scan", releaseBound.isNotEmpty())
        assertEquals(emptyList<String>(), releaseBound.filter { "AwakeningOverride" in it.readText() }.map { it.path })
    }

    @Test
    fun `only the enum and the guarded repository mention the override source in production`() {
        val source = AwakeningSource.DEBUG_OVERRIDE.name
        val mentions = sources("main", "release").filter { source in it.readText() }.map { it.name }.toSet()
        assertEquals(setOf("ClassAwakeningRepository.kt", "ClassAwakeningRepositoryImpl.kt"), mentions)
    }

    @Test
    fun `the debug manifest registers the override`() {
        assertTrue("com.ascend.debug.AwakeningOverrideActivity" in File("src/debug/AndroidManifest.xml").readText())
    }
}
