package com.ascend.release

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Fast source-set guard: debug-only launchers, the awakening override, and prototype screens
 * must stay unreachable from a release build. Prototype *widgets* still live under `main`
 * because production Status reuses them; this test does not ban those packages. It bans the
 * debug activities from release-bound production sources, and it bans production navigation
 * from opening prototype screens.
 *
 * Working directory for unit tests is the `app/` module root.
 */
class ReleaseSafetyGuardTest {
    @Test
    fun `debug source set still declares every debug-only launcher`() {
        val debugManifest = File("src/debug/AndroidManifest.xml").readText()
        DEBUG_ONLY_ACTIVITIES.forEach { activity ->
            assertTrue("$activity must stay registered in the debug manifest", activity in debugManifest)
            val simpleName = activity.substringAfterLast('.')
            val source =
                File("src/debug").walk().firstOrNull { it.isFile && it.name == "$simpleName.kt" }
            assertTrue("$simpleName.kt must stay in the debug source set", source != null)
        }
    }

    @Test
    fun `release-bound production sources never name a debug-only activity`() {
        val releaseBound = productionReleaseSources()
        assertTrue("expected production main sources to scan", releaseBound.isNotEmpty())
        val leaks =
            releaseBound.flatMap { file ->
                val text = file.readText()
                DEBUG_ONLY_NEEDLES.filter { it in text }.map { "${file.path}: $it" }
            }
        assertEquals(emptyList<String>(), leaks)
    }

    @Test
    fun `main and release manifests never register debug-only launchers`() {
        listOf("src/main/AndroidManifest.xml", "src/release/AndroidManifest.xml").forEach { path ->
            val manifest = File(path)
            if (!manifest.exists()) return@forEach
            val text = manifest.readText()
            (DEBUG_ONLY_ACTIVITIES + DEBUG_ONLY_LABELS).forEach { needle ->
                assertFalse("$path must not mention $needle", needle in text)
            }
        }
    }

    @Test
    fun `production navigation never opens a prototype or debug screen`() {
        val navigationFiles =
            listOf(
                File("src/main/java/com/ascend/MainActivity.kt"),
                File("src/main/java/com/ascend/navigation/AscendApp.kt"),
                File("src/main/java/com/ascend/navigation/AscendRoot.kt"),
                File("src/main/java/com/ascend/navigation/AscendDestinations.kt"),
                File("src/main/java/com/ascend/navigation/CommunityNavigation.kt"),
            )
        navigationFiles.forEach { file ->
            assertTrue("${file.path} should exist", file.exists())
            val text = file.readText()
            PRODUCTION_NAV_FORBIDDEN.forEach { needle ->
                assertFalse("${file.path} must not reach $needle", needle in text)
            }
        }
    }

    private fun productionReleaseSources(): List<File> =
        listOf("main", "release").flatMap { set ->
            val root = File("src/$set")
            if (!root.exists()) {
                emptyList()
            } else {
                root.walk()
                    .filter { it.isFile && it.extension in setOf("kt", "xml") }
                    .filterNot { "/prototype/" in it.path.replace('\\', '/') }
                    .toList()
            }
        }

    private companion object {
        val DEBUG_ONLY_ACTIVITIES =
            listOf(
                "com.ascend.prototype.AscendMotionPrototypeActivity",
                "com.ascend.prototype.StatusPrototypeActivity",
                "com.ascend.prototype.YourAscendedPrototypeActivity",
                "com.ascend.prototype.AscendedStatusFieldPrototypeActivity",
                "com.ascend.prototype.DailyResourcePrototypeActivity",
                "com.ascend.prototype.DungeonPrototypeActivity",
                "com.ascend.debug.YourAscendedDebugActivity",
                "com.ascend.debug.AwakeningOverrideActivity",
            )

        val DEBUG_ONLY_LABELS =
            listOf(
                "Ascend Motion Prototype",
                "Ascend Status Prototype",
                "Ascend Your Ascended",
                "Ascend Ascended Field",
                "Ascend Daily Resources",
                "Ascend Dungeon Prototype",
                "Ascend · Your Ascended (debug)",
                "Ascend · Awaken classes (debug)",
            )

        val PROTOTYPE_SCREENS =
            listOf(
                "AscendMotionPrototypeScreen",
                "RevisedStatusPrototypeScreen",
                "YourAscendedPrototypeScreen",
                "AscendedStatusFieldScreen",
                "DailyResourcePrototypeScreen",
                "DungeonPrototypeScreen",
            )

        val DEBUG_ONLY_NEEDLES =
            DEBUG_ONLY_ACTIVITIES.map { it.substringAfterLast('.') } +
                DEBUG_ONLY_ACTIVITIES +
                listOf("AwakeningOverrideRequest")

        val PRODUCTION_NAV_FORBIDDEN =
            DEBUG_ONLY_NEEDLES +
                PROTOTYPE_SCREENS +
                listOf(
                    "feature.ascended.prototype",
                    "feature.dungeon.prototype",
                    "com.ascend.prototype",
                    "com.ascend.debug",
                )
    }
}
