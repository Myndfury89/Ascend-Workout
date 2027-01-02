package com.ascend.feature.ascended

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source guards for the Your Ascended production surface:
 *  - production code must NEVER depend on prototype code (the allowed direction is prototype -> production);
 *  - the read-only presentation surface must not reference any progression-mutation path.
 */
class YourAscendedArchitectureTest {
    private val root = File("src/main/java/com/ascend/feature/ascended")

    /** Production Ascended files: the model + presentation + class-sheet packages and the two top files. */
    private fun productionFiles(): List<File> =
        buildList {
            addAll(File(root, "model").walk().filter { it.isFile && it.extension == "kt" })
            addAll(File(root, "presentation").walk().filter { it.isFile && it.extension == "kt" })
            addAll(File(root, "classsheet").walk().filter { it.isFile && it.extension == "kt" })
            add(File(root, "YourAscendedViewModel.kt"))
            add(File(root, "YourAscendedScreen.kt"))
        }.filter { it.exists() }

    @Test
    fun `production ascended code never imports prototype code`() {
        val files = productionFiles()
        assertTrue("expected to find production ascended files to scan", files.isNotEmpty())
        val forbidden = listOf("feature.ascended.prototype", "feature.dashboard.prototype")
        files.forEach { file ->
            val text = file.readText()
            forbidden.forEach { needle ->
                assertTrue(
                    "${file.name} must not reference prototype code ($needle) — production must not depend on prototype",
                    !text.contains(needle),
                )
            }
        }
    }

    @Test
    fun `production ascended code references no progression-mutation path`() {
        val files = productionFiles()
        val forbidden =
            listOf(
                "ProgressionRepository",
                "QuestRepository",
                "WorkoutRepository",
                "SkillRepository",
                "AttributeRepository",
                "ReadinessRepository",
                "ClassProgressionRepository",
                "awardXp",
                "awardAttribute",
                "unlockSkill",
                "completeQuest",
                "completeWorkout",
                // The cosmetic body base is chosen by the player and must never be derived from the
                // physiological onboarding datum.
                "physiologySex",
            )
        files.forEach { file ->
            val text = file.readText()
            forbidden.forEach { needle ->
                assertTrue(
                    "${file.name} must not reference a progression-mutation path ($needle) — Your Ascended is read-only",
                    !text.contains(needle),
                )
            }
        }
    }

    /**
     * The sheet is the single writer on the Your Ascended surface, and it writes only through
     * [com.ascend.core.domain.repository.ClassRepository.setClasses]. No ascended file may call the
     * class-XP / proficiency / seeding mutators, and `setClasses` is confined to the sheet ViewModel.
     */
    @Test
    fun `only the class sheet writes and only through setClasses`() {
        val ktFiles = root.walk().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("expected ascended kotlin files to scan", ktFiles.isNotEmpty())
        val forbiddenWriters = listOf("awardClassXp", "awardProficiency", "seedDefinitions")
        ktFiles.forEach { file ->
            val text = file.readText()
            forbiddenWriters.forEach { writer ->
                assertTrue(
                    "${file.name} must not call $writer — the sheet's only write is setClasses",
                    !text.contains(writer),
                )
            }
        }
        val setClassesCallers = ktFiles.filter { it.readText().contains("setClasses") }.map { it.name }.sorted()
        assertEquals(listOf("ClassSheetViewModel.kt"), setClassesCallers)
    }
}
