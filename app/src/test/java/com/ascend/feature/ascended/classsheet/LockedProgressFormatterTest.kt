package com.ascend.feature.ascended.classsheet

import com.ascend.core.domain.build.BuildCharacteristic
import com.ascend.core.domain.build.BuildClass
import com.ascend.core.domain.build.BuildProfile
import com.ascend.core.domain.build.BuildTrend
import com.ascend.core.domain.build.CharacteristicScore
import com.ascend.core.domain.build.ClassAffinity
import com.ascend.core.domain.build.ClassBuildSignature
import com.ascend.core.domain.build.ClassBuildSignatures
import com.ascend.core.domain.build.EvidenceState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure checks for the Locked-row copy (D1). No Android, no resources — the formatter is a pure object. */
class LockedProgressFormatterTest {
    // Guardian's defining (top-weighted) characteristic is Strength — a clean, non-tied maximum.
    private val guardian: ClassBuildSignature = ClassBuildSignatures.of(BuildClass.GUARDIAN)

    private fun affinity(coverage: Double): ClassAffinity =
        ClassAffinity(
            buildClass = BuildClass.GUARDIAN,
            affinity = 0.0,
            coverage = coverage,
            confidence = 0.0,
            dominantEligible = false,
        )

    private fun profileWith(
        characteristic: BuildCharacteristic,
        state: EvidenceState,
    ): BuildProfile =
        BuildProfile(
            scores =
                mapOf(
                    characteristic to
                        CharacteristicScore(characteristic, 50.0, state, BuildTrend.UNKNOWN, 0.5),
                ),
            overallConfidence = 0.5,
            windowDays = 28,
        )

    @Test
    fun `no snapshot shows no training data yet`() {
        val progress = LockedProgressFormatter.format(affinity = null, signature = guardian, profile = null)
        assertEquals("No training data yet. Log workouts to start awakening.", progress.coverageLine)
        assertNull(progress.traitLine)
    }

    @Test
    fun `coverage below the gate shows percent of fifty`() {
        val profile = profileWith(BuildCharacteristic.STRENGTH, EvidenceState.ZERO)
        val progress = LockedProgressFormatter.format(affinity(coverage = 0.30), guardian, profile)
        assertTrue(progress.coverageLine, progress.coverageLine.contains("30%"))
        assertTrue(progress.coverageLine, progress.coverageLine.contains("of 50%"))
        assertTrue(progress.coverageLine, progress.coverageLine.contains("needed"))
    }

    @Test
    fun `coverage at the gate reads met`() {
        val profile = profileWith(BuildCharacteristic.STRENGTH, EvidenceState.OK)
        val progress = LockedProgressFormatter.format(affinity(coverage = 0.50), guardian, profile)
        assertTrue(progress.coverageLine, progress.coverageLine.contains("50%"))
        assertTrue(progress.coverageLine, progress.coverageLine.contains("met"))
    }

    @Test
    fun `defining trait ok reads established`() {
        val profile = profileWith(BuildCharacteristic.STRENGTH, EvidenceState.OK)
        val progress = LockedProgressFormatter.format(affinity(coverage = 0.60), guardian, profile)
        assertEquals("Strength: established", progress.traitLine)
    }

    @Test
    fun `defining trait insufficient reads building with two days needed`() {
        val profile = profileWith(BuildCharacteristic.STRENGTH, EvidenceState.INSUFFICIENT)
        val progress = LockedProgressFormatter.format(affinity(coverage = 0.20), guardian, profile)
        assertTrue(progress.traitLine, progress.traitLine!!.contains("building"))
        assertTrue(progress.traitLine, progress.traitLine!!.contains("2"))
    }

    @Test
    fun `defining trait zero or unavailable reads no qualifying training`() {
        val zero =
            LockedProgressFormatter.format(
                affinity(coverage = 0.10),
                guardian,
                profileWith(BuildCharacteristic.STRENGTH, EvidenceState.ZERO),
            )
        assertEquals("Strength: no qualifying training yet", zero.traitLine)

        val unavailable =
            LockedProgressFormatter.format(
                affinity(coverage = 0.10),
                guardian,
                profileWith(BuildCharacteristic.STRENGTH, EvidenceState.UNAVAILABLE),
            )
        assertEquals("Strength: no qualifying training yet", unavailable.traitLine)
    }

    @Test
    fun `rounding matches build analysis`() {
        // 0.666 * 100 = 66.6 → 67 (rounded, not truncated to 66), the same roundToInt Build Analysis uses.
        val profile = profileWith(BuildCharacteristic.STRENGTH, EvidenceState.ZERO)
        val progress = LockedProgressFormatter.format(affinity(coverage = 0.666), guardian, profile)
        assertTrue(progress.coverageLine, progress.coverageLine.contains("67%"))
    }
}
