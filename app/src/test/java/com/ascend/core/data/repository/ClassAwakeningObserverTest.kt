@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.ascend.core.data.repository

import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.domain.build.BuildAffinityResult
import com.ascend.core.domain.build.BuildClass
import com.ascend.core.domain.build.BuildProfile
import com.ascend.core.domain.build.BuildProfileRepository
import com.ascend.core.domain.build.BuildProfileSnapshot
import com.ascend.core.domain.build.ClassAffinity
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.classes.ClassAwakeningRepository
import com.ascend.core.domain.classes.ClassCatalog
import com.ascend.core.domain.classes.EvaluateClassAwakeningUseCase
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.ClassXpAward
import com.ascend.core.model.ClassChangeSource
import com.ascend.core.model.ClassDefinition
import com.ascend.core.model.ClassHistory
import com.ascend.core.model.ClassProgress
import com.ascend.core.model.PlayerClassSelection
import com.ascend.core.model.XpSourceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassAwakeningObserverTest {
    @Test
    fun `a new snapshot triggers evaluation`() =
        runTest(UnconfinedTestDispatcher()) {
            val harness = Harness(backgroundScope)
            harness.observer.start()
            advanceUntilIdle()
            harness.emit(snapshot(computedAt = 100L, coverage = 0.8))
            advanceUntilIdle()
            assertEquals(1, harness.classes.definitionCalls)
            assertEquals(setOf("berserker"), harness.awakenings.storedIds(LOCAL_USER_ID))
            assertEquals(AwakeningSource.BUILD_AFFINITY, harness.awakenings.onlySource())
        }

    @Test
    fun `the same computedAt is evaluated once`() =
        runTest(UnconfinedTestDispatcher()) {
            val harness = Harness(backgroundScope)
            harness.observer.start()
            advanceUntilIdle()
            harness.emit(snapshot(computedAt = 100L, coverage = 0.8))
            advanceUntilIdle()
            harness.emit(snapshot(computedAt = 100L, coverage = 0.95))
            advanceUntilIdle()
            assertEquals(1, harness.classes.definitionCalls)
        }

    @Test
    fun `an upstream error is swallowed and does not crash the scope`() =
        runTest(UnconfinedTestDispatcher()) {
            val harness = Harness(backgroundScope)
            harness.profiles.failAfterFirst = true
            harness.observer.start()
            advanceUntilIdle()
            // The value before the failure is evaluated, and the failure does not escape the scope.
            assertEquals(1, harness.classes.definitionCalls)
            assertEquals(setOf("berserker"), harness.awakenings.storedIds(LOCAL_USER_ID))
            assertTrue(backgroundScope.coroutineContext[Job]!!.isActive)
        }

    @Test
    fun `an evaluator exception does not stop later snapshots`() =
        runTest(UnconfinedTestDispatcher()) {
            val harness = Harness(backgroundScope)
            harness.classes.failFirstDefinitions = true
            harness.observer.start()
            advanceUntilIdle()
            harness.emit(snapshot(computedAt = 1L, coverage = 0.8))
            advanceUntilIdle()
            harness.emit(snapshot(computedAt = 2L, coverage = 0.8))
            advanceUntilIdle()
            assertEquals(2, harness.classes.definitionCalls)
            assertEquals(setOf("berserker"), harness.awakenings.storedIds(LOCAL_USER_ID))
            assertTrue(backgroundScope.coroutineContext[Job]!!.isActive)
        }

    @Test
    fun `start is idempotent`() =
        runTest(UnconfinedTestDispatcher()) {
            val harness = Harness(backgroundScope)
            harness.observer.start()
            harness.observer.start()
            advanceUntilIdle()
            harness.emit(snapshot(computedAt = 50L, coverage = 0.8))
            advanceUntilIdle()
            assertEquals(1, harness.classes.definitionCalls)
            assertEquals(setOf("berserker"), harness.awakenings.storedIds(LOCAL_USER_ID))
        }

    @Test
    fun `start seeds missing definitions once`() =
        runTest(UnconfinedTestDispatcher()) {
            val harness = Harness(backgroundScope)
            harness.observer.start()
            advanceUntilIdle()
            // Seeding runs at app start before any snapshot arrives, so an existing install gains new rows.
            assertEquals(1, harness.classes.seedCalls)
            harness.observer.start()
            advanceUntilIdle()
            assertEquals(1, harness.classes.seedCalls)
        }
}

private class Harness(scope: CoroutineScope) {
    val profiles = ScriptedBuildProfiles()
    val classes = CountingClassRepository()
    val awakenings = MemoryAwakeningRepository()
    val observer = ClassAwakeningObserver(classes, profiles, EvaluateClassAwakeningUseCase(classes, awakenings), scope)

    fun emit(snapshot: BuildProfileSnapshot) {
        profiles.snapshots.value = snapshot
    }
}

private fun snapshot(
    computedAt: Long,
    coverage: Double,
): BuildProfileSnapshot {
    val affinity =
        ClassAffinity(
            buildClass = BuildClass.BERSERKER,
            affinity = coverage,
            coverage = coverage,
            confidence = coverage,
            dominantEligible = true,
        )
    return BuildProfileSnapshot(
        computedAt = computedAt,
        profile = BuildProfile(scores = emptyMap(), overallConfidence = 0.0, windowDays = 28),
        affinities = BuildAffinityResult(ranked = listOf(affinity), dominant = affinity),
    )
}

private class ScriptedBuildProfiles : BuildProfileRepository {
    val snapshots = MutableStateFlow<BuildProfileSnapshot?>(null)

    /** Emits one eligible snapshot, then fails the flow the way a closed database would. */
    var failAfterFirst: Boolean = false

    override fun observe(userId: String): Flow<BuildProfileSnapshot?> =
        if (failAfterFirst) {
            flow {
                emit(snapshot(computedAt = 1L, coverage = 0.8))
                error("database closed")
            }
        } else {
            snapshots
        }

    override suspend fun latest(userId: String): BuildProfileSnapshot? = null

    override suspend fun save(
        userId: String,
        snapshot: BuildProfileSnapshot,
    ) = Unit
}

private class CountingClassRepository : ClassRepository {
    var definitionCalls: Int = 0
    var seedCalls: Int = 0
    var failFirstDefinitions: Boolean = false

    override suspend fun definitions(): List<ClassDefinition> {
        definitionCalls++
        if (failFirstDefinitions && definitionCalls == 1) error("evaluator failed")
        return ClassCatalog.ALL
    }

    override suspend fun seedDefinitions() {
        seedCalls++
    }

    override fun observeDefinitions(): Flow<List<ClassDefinition>> = error("unused")

    override suspend fun definition(classId: String?): ClassDefinition? = error("unused")

    override suspend fun getSelection(userId: String): PlayerClassSelection = error("unused")

    override fun observeSelection(userId: String): Flow<PlayerClassSelection> = error("unused")

    override suspend fun setClasses(
        userId: String,
        primaryClassId: String?,
        secondaryClassId: String?,
        selectionReason: String?,
        changeSource: ClassChangeSource,
    ) = error("unused")

    override suspend fun getHistory(userId: String): List<ClassHistory> = error("unused")

    override suspend fun awardClassXp(
        userId: String,
        classId: String,
        amount: Long,
        sourceType: XpSourceType,
        sourceId: String,
    ): ClassXpAward = error("unused")

    override suspend fun awardProficiency(
        userId: String,
        proficiencyKey: String,
        amount: Long,
        sourceType: XpSourceType,
        sourceId: String,
    ) = error("unused")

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

private class MemoryAwakeningRepository : ClassAwakeningRepository {
    private val rows = linkedMapOf<String, AwakeningSource>()

    fun onlySource(): AwakeningSource = rows.values.single()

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
        rows[key] = source
        return true
    }

    override fun observe(userId: String): Flow<Set<String>> = error("unused")

    override suspend fun ids(userId: String): Set<String> = storedIds(userId)

    override suspend fun isAwake(
        userId: String,
        classId: String,
    ): Boolean = classId in ids(userId)
}
