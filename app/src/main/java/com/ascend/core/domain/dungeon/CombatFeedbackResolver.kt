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
