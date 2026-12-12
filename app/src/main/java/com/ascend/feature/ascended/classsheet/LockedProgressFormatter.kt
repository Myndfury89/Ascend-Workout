package com.ascend.feature.ascended.classsheet

import com.ascend.core.domain.build.BuildProfile
import com.ascend.core.domain.build.BuildTuning
import com.ascend.core.domain.build.ClassAffinity
import com.ascend.core.domain.build.ClassBuildSignature
import com.ascend.core.domain.build.EvidenceState
import kotlin.math.roundToInt

/** The two progress lines shown under a Locked class row. [traitLine] is absent before any snapshot. */
data class LockedProgress(
    val coverageLine: String,
    val traitLine: String?,
)

/**
 * Turns a class's cached affinity + the resolved [BuildProfile] into the Locked-row progress copy
 * (D1, locked 2026-12-01). Pure — it never reads Android resources or mutates anything, so the same
 * text is asserted directly in unit tests.
 *
 * The master plan's "Speed 1 of 2 days" is deliberately not used: the cached snapshot stores a
 * per-characteristic [EvidenceState], not qualifying-day counts, so the trait line reads a stage
 * ("building (2 qualifying days needed)") rather than an exact count. Rounding matches Build
 * Analysis (`BuildIdentityScreen.pct`), so a coverage shown on both surfaces reads the same.
 */
object LockedProgressFormatter {
    private const val PERCENT = 100.0
    private const val NO_COVERAGE = 0.0

    /** Qualifying days a sparse signal needs to reach OK; matches [BuildTuning.sparseGuardMinSessions]. */
    private const val QUALIFYING_DAYS = 2

    private val GATE_PERCENT = (BuildTuning().dominantCoverageGate * PERCENT).roundToInt()

    fun format(
        affinity: ClassAffinity?,
        signature: ClassBuildSignature,
        profile: BuildProfile?,
    ): LockedProgress {
        if (profile == null) {
            return LockedProgress(
                coverageLine = "No training data yet. Log workouts to start awakening.",
                traitLine = null,
            )
        }
        return LockedProgress(
            coverageLine = coverageLine(affinity?.coverage ?: NO_COVERAGE),
            traitLine = traitLine(signature, profile),
        )
    }

    private fun coverageLine(coverage: Double): String {
        val percent = (coverage * PERCENT).roundToInt()
        return if (percent >= GATE_PERCENT) {
            "Coverage $percent% of $GATE_PERCENT% — met"
        } else {
            "Coverage $percent% of $GATE_PERCENT% needed"
        }
    }

    private fun traitLine(
        signature: ClassBuildSignature,
        profile: BuildProfile,
    ): String? {
        val top = signature.topCharacteristic ?: return null
        val label = top.name.lowercase().replaceFirstChar { it.uppercase() }
        val stage =
            when (profile[top]?.state) {
                EvidenceState.OK -> "established"
                EvidenceState.INSUFFICIENT -> "building ($QUALIFYING_DAYS qualifying days needed)"
                else -> "no qualifying training yet"
            }
        return "$label: $stage"
    }
}
