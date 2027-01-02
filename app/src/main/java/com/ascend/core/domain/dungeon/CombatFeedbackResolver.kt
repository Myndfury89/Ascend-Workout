package com.ascend.core.domain.dungeon

/** Picks one feedback tier from the highest qualifying improvement. */
object CombatFeedbackResolver {
    fun resolve(
        hits: List<CriticalHitLine>,
        exploit: WeaknessExploit?,
        prBonus: Boolean,
    ): CombatFeedback {
        val band = exploit?.band
        return when {
            prBonus || band == MicroProgressionBand.VERIFIED_PR -> CombatFeedback.BREAKTHROUGH
            band == MicroProgressionBand.SIGNIFICANT -> CombatFeedback.HEAVY_CRITICAL
            hits.isNotEmpty() ||
                band == MicroProgressionBand.SMALL ||
                band == MicroProgressionBand.MEANINGFUL -> CombatFeedback.CRITICAL_HIT
            else -> CombatFeedback.HIT
        }
    }

    fun headline(feedback: CombatFeedback): String =
        when (feedback) {
            CombatFeedback.HIT -> AdaptiveWeaknessBalance.FEEDBACK_HIT
            CombatFeedback.CRITICAL_HIT -> AdaptiveWeaknessBalance.FEEDBACK_CRITICAL_HIT
            CombatFeedback.HEAVY_CRITICAL -> AdaptiveWeaknessBalance.FEEDBACK_HEAVY_CRITICAL
            CombatFeedback.BREAKTHROUGH -> AdaptiveWeaknessBalance.FEEDBACK_BREAKTHROUGH
            CombatFeedback.EXECUTION -> AdaptiveWeaknessBalance.FEEDBACK_EXECUTION
        }

    /** Presentation-only. Overkill never changes loot odds, XP, or physical requirements. */
    fun overkill(
        hitDamage: Int,
        remainingHp: Int = AdaptiveBoss.HP,
    ): Int = (hitDamage - remainingHp).coerceAtLeast(0)

    fun percentCopy(recap: WeaknessRecap): CombatPercentCopy {
        val bonus = recap.weaknessBonusPercent.coerceAtLeast(0)
        val bonusLine =
            if (bonus == 0) {
                AdaptiveWeaknessBalance.BASE_DAMAGE_ZERO
            } else {
                "+$bonus% CRITICAL DAMAGE"
            }
        val classLine =
            if (recap.classAffinity) {
                "+${AdaptiveWeaknessBalance.CLASS_AFFINITY_PERCENT}% ${AdaptiveWeaknessBalance.CLASS_RESONANCE_DISPLAY}"
            } else {
                null
            }
        val uncapped = CombatModifierCalculator.uncappedPercent(bonus, recap.classAffinity)
        val capped = recap.combatPercent < uncapped
        val totalLine =
            if (recap.classAffinity || capped) {
                "TOTAL ${recap.combatPercent}%"
            } else {
                null
            }
        return CombatPercentCopy(
            bonusLine = bonusLine,
            classLine = classLine,
            totalLine = totalLine,
            cappedLine = if (capped) AdaptiveWeaknessBalance.CAPPED_AT_HARD_CAP else null,
        )
    }

    fun accessibilityLabel(
        recap: WeaknessRecap,
        execution: Boolean = false,
    ): String {
        val copy = percentCopy(recap)
        val title =
            if (execution) {
                AdaptiveWeaknessBalance.FEEDBACK_EXECUTION
            } else {
                recap.headline
            }
        val parts =
            mutableListOf(title, copy.bonusLine, recap.hitDamage.toString())
        copy.classLine?.let(parts::add)
        copy.totalLine?.let(parts::add)
        copy.cappedLine?.let(parts::add)
        if (execution && recap.overkill > 0) parts += "Overkill ${recap.overkill}"
        return parts.joinToString(". ")
    }

    fun recordLine(exploit: WeaknessExploit?): String? {
        if (exploit == null) return null
        val before = formatValue(exploit.previousValue)
        val after = formatValue(exploit.currentValue)
        return "${exploit.exerciseName} $before ${exploit.displayUnit} → $after ${exploit.displayUnit}"
    }

    private fun formatValue(value: Double): String {
        val rounded = (value * TENTHS).toInt() / TENTHS
        return if (rounded % WHOLE == 0.0) rounded.toInt().toString() else rounded.toString()
    }

    private const val TENTHS = 10.0
    private const val WHOLE = 1.0
}

/** Overlay copy for the bonus that was applied to this hit. */
data class CombatPercentCopy(
    val bonusLine: String,
    val classLine: String? = null,
    val totalLine: String? = null,
    val cappedLine: String? = null,
) {
    val lines: List<String>
        get() = listOfNotNull(bonusLine, classLine, totalLine, cappedLine)
}
