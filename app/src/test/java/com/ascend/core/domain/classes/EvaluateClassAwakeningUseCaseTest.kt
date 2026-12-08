package com.ascend.core.domain.classes

import com.ascend.core.domain.build.BuildAffinityResult
import com.ascend.core.domain.build.BuildClass
import com.ascend.core.domain.build.BuildProfile
import com.ascend.core.domain.build.BuildProfileSnapshot
import com.ascend.core.domain.build.BuildTuning
import com.ascend.core.domain.build.ClassAffinity
import com.ascend.core.domain.build.ClassBuildSignatures
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.ClassXpAward
import com.ascend.core.model.ClassChangeSource
import com.ascend.core.model.ClassDefinition
import com.ascend.core.model.ClassHistory
import com.ascend.core.model.ClassProgress
import com.ascend.core.model.PlayerClassSelection
import com.ascend.core.model.XpSourceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluateClassAwakeningUseCaseTest {
    private val userId = "u1"
    private val classes = RecordingClassRepository()
    private val awakenings = RecordingAwakeningRepository()
    private val useCase = EvaluateClassAwakeningUseCase(classes, awakenings)

    @Test
    fun `awakens a defined class when dominantEligible`() =
        runTest {
            val awakened = useCase.evaluate(userId, snapshot(1_700L, affinity(BuildClass.BERSERKER, 0.8, true)))
            assertEquals(listOf("berserker"), awakened)
            assertEquals(setOf("berserker"), awakenings.storedIds(userId))
            assertEquals(AwakeningSource.BUILD_AFFINITY, awakenings.row("berserker").source)
            assertEquals(1_700L, awakenings.row("berserker").awakenedAt)
        }

    @Test
    fun `does not awaken below the coverage gate`() =
        runTest {
            val awakened = useCase.evaluate(userId, snapshot(2L, affinity(BuildClass.BERSERKER, 0.49, false)))
            assertTrue(awakened.isEmpty())
            assertTrue(awakenings.rows.isEmpty())
        }

    @Test
    fun `does not awaken when the defining trait is not OK`() =
        runTest {
            // Coverage clears the gate, but the calculator left the class ineligible.
            val awakened = useCase.evaluate(userId, snapshot(3L, affinity(BuildClass.MONK, 0.8, false)))
            assertTrue(awakened.isEmpty())
            assertTrue(awakenings.rows.isEmpty())
        }

    @Test
    fun `awakens several classes in one pass`() =
        runTest {
            val snap =
                snapshot(
                    4L,
                    affinity(BuildClass.MONK, 0.9, true),
                    affinity(BuildClass.MAGE, 0.7, true),
                    affinity(BuildClass.BERSERKER, 0.2, false),
                )
            assertEquals(listOf("monk", "mage"), useCase.evaluate(userId, snap))
            assertEquals(setOf("monk", "mage"), awakenings.storedIds(userId))
        }

    @Test
    fun `never revokes on a later ineligible snapshot`() =
        runTest {
            useCase.evaluate(userId, snapshot(5L, affinity(BuildClass.BERSERKER, 0.8, true)))
            val later = useCase.evaluate(userId, snapshot(6L, affinity(BuildClass.BERSERKER, 0.1, false)))
            assertTrue(later.isEmpty())
            assertEquals(setOf("berserker"), awakenings.storedIds(userId))
            assertEquals(AwakeningSource.BUILD_AFFINITY, awakenings.row("berserker").source)
        }

    @Test
    fun `is idempotent across repeated snapshots`() =
        runTest {
            val snap = snapshot(7L, affinity(BuildClass.MAGE, 0.8, true))
            assertEquals(listOf("mage"), useCase.evaluate(userId, snap))
            assertEquals(emptyList<String>(), useCase.evaluate(userId, snap))
            assertEquals(1, awakenings.rows.size)
        }

    @Test
    fun `skips classes that are already awake, including starters`() =
        runTest {
            awakenings.alreadyAwake = setOf("berserker", "ranger")
            val snap =
                snapshot(
                    8L,
                    affinity(BuildClass.BERSERKER, 0.9, true),
                    affinity(BuildClass.RANGER, 0.9, true),
                    affinity(BuildClass.MONK, 0.8, true),
                )
            // Ranger is a real, enabled definition now, but it is already awake, so only Monk is written.
            classes.definitions = ClassCatalog.ALL
            assertEquals(listOf("monk"), useCase.evaluate(userId, snap))
            assertEquals(setOf("monk"), awakenings.storedIds(userId))
        }

    @Test
    fun `ignores eligible classes with no definition`() =
        runTest {
            // A build can resemble a class the install has not seeded yet; drop Ranger's definition.
            classes.definitions = ClassCatalog.ALL.filter { it.id != BuildClass.RANGER.id }
            val awakened = useCase.evaluate(userId, snapshot(9L, affinity(BuildClass.RANGER, 0.9, true)))
            assertTrue("unseeded ranger must not be written", awakened.isEmpty())
            assertTrue(awakenings.rows.isEmpty())
            assertEquals(0, classes.setClassesCalls)
        }

    @Test
    fun `ignores disabled definitions`() =
        runTest {
            classes.definitions =
                ClassCatalog.ALL.map { if (it.id == BuildClass.RANGER.id) it.copy(enabled = false) else it }
            val awakened = useCase.evaluate(userId, snapshot(10L, affinity(BuildClass.RANGER, 0.9, true)))
            assertTrue(awakened.isEmpty())
            assertTrue(awakenings.rows.isEmpty())
        }

    @Test
    fun `writes no XP, proficiency, or selection`() =
        runTest {
            useCase.evaluate(userId, snapshot(11L, affinity(BuildClass.BERSERKER, 0.8, true)))
            assertEquals(setOf("berserker"), awakenings.storedIds(userId))
            assertEquals(0, classes.setClassesCalls)
            assertEquals(0, classes.awardXpCalls)
            assertEquals(0, classes.awardProficiencyCalls)
        }

    @Test
    fun `stores BUILD_AFFINITY with coverage, gate and top characteristic evidence`() =
        runTest {
            val computedAt = 1_700_000_000_000L
            useCase.evaluate(userId, snapshot(computedAt, affinity(BuildClass.BERSERKER, 0.8, true)))
            val row = awakenings.row("berserker")
            assertEquals(AwakeningSource.BUILD_AFFINITY, row.source)
            assertEquals(computedAt, row.awakenedAt)
            val evidence = Json.parseToJsonElement(row.evidenceJson!!).jsonObject
            assertEquals(setOf("coverage", "gate", "topCharacteristic", "computedAt"), evidence.keys)
            assertEquals(0.8, evidence.getValue("coverage").jsonPrimitive.double, 0.0)
            assertEquals(BuildTuning().dominantCoverageGate, evidence.getValue("gate").jsonPrimitive.double, 0.0)
            assertEquals(
                ClassBuildSignatures.of(BuildClass.BERSERKER).topCharacteristic?.name,
                evidence.getValue("topCharacteristic").jsonPrimitive.content,
            )
            assertEquals("STRENGTH", evidence.getValue("topCharacteristic").jsonPrimitive.content)
            assertEquals(computedAt, evidence.getValue("computedAt").jsonPrimitive.long)
        }

    private fun affinity(
        buildClass: BuildClass,
        coverage: Double,
        dominantEligible: Boolean,
    ): ClassAffinity =
        ClassAffinity(
            buildClass = buildClass,
            affinity = coverage,
            coverage = coverage,
            confidence = coverage,
            dominantEligible = dominantEligible,
        )

    private fun snapshot(
        computedAt: Long,
        vararg affinities: ClassAffinity,
    ): BuildProfileSnapshot =
        BuildProfileSnapshot(
            computedAt = computedAt,
            profile = BuildProfile(scores = emptyMap(), overallConfidence = 0.0, windowDays = 28),
            affinities =
                BuildAffinityResult(
                    ranked = affinities.toList(),
                    dominant = affinities.firstOrNull { it.dominantEligible },
                ),
        )
}

private class RecordingClassRepository : ClassRepository {
    var definitions: List<ClassDefinition> = ClassCatalog.ALL
    var setClassesCalls: Int = 0
    var awardXpCalls: Int = 0
    var awardProficiencyCalls: Int = 0

    override suspend fun seedDefinitions() = error("unused")

    override suspend fun definitions(): List<ClassDefinition> = definitions

    override fun observeDefinitions(): Flow<List<ClassDefinition>> = error("unused")

    override suspend fun definition(classId: String?): ClassDefinition? = definitions.firstOrNull { it.id == classId }

    override suspend fun getSelection(userId: String): PlayerClassSelection = error("unused")

    override fun observeSelection(userId: String): Flow<PlayerClassSelection> = error("unused")

    override suspend fun setClasses(
        userId: String,
        primaryClassId: String?,
        secondaryClassId: String?,
        selectionReason: String?,
        changeSource: ClassChangeSource,
    ) {
        setClassesCalls++
    }

    override suspend fun getHistory(userId: String): List<ClassHistory> = error("unused")

    override suspend fun awardClassXp(
        userId: String,
        classId: String,
        amount: Long,
        sourceType: XpSourceType,
        sourceId: String,
    ): ClassXpAward {
        awardXpCalls++
        return ClassXpAward(classId, amount, 1, false, false)
    }

    override suspend fun awardProficiency(
        userId: String,
        proficiencyKey: String,
        amount: Long,
        sourceType: XpSourceType,
        sourceId: String,
    ) {
        awardProficiencyCalls++
    }

    override suspend fun classLevel(
        userId: String,
        classId: String,
    ): Int = error("unused")

    override suspend fun classProgress(
        userId: String,
        classId: String,
    ): ClassProgress = error("unused")

    override suspend fun totalClassXp(
        userId: String,
        classId: String,
    ): Long = error("unused")

    override suspend fun totalProficiency(
        userId: String,
        proficiencyKey: String,
    ): Long = error("unused")
}

private class RecordingAwakeningRepository : ClassAwakeningRepository {
    var alreadyAwake: Set<String> = emptySet()
    val rows = linkedMapOf<String, StoredAwakening>()

    data class StoredAwakening(
        val source: AwakeningSource,
        val evidenceJson: String?,
        val awakenedAt: Long,
    )

    fun row(classId: String): StoredAwakening = rows.entries.first { it.key.substringAfter(':') == classId }.value

    fun storedIds(userId: String): Set<String> {
        return rows
            .filterKeys { it.startsWith("$userId:") }
            .map { it.key.substringAfter(':') }
            .toSet()
    }

    override suspend fun awaken(
        userId: String,
        classId: String,
        source: AwakeningSource,
        evidenceJson: String?,
        awakenedAt: Long,
    ): Boolean {
        val key = "$userId:$classId"
        if (key in rows) return false
        rows[key] = StoredAwakening(source, evidenceJson, awakenedAt)
        return true
    }

    override fun observe(userId: String): Flow<Set<String>> = error("unused")

    override suspend fun ids(userId: String): Set<String> = alreadyAwake + storedIds(userId)

    override suspend fun isAwake(
        userId: String,
        classId: String,
    ): Boolean = classId in ids(userId)
}
