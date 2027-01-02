package com.ascend.core.domain.dungeon

/** Caps combat so extra workload can never produce unbounded damage. */
object CombatModifierCalculator {
    fun combatPercent(
        weaknessBonusPercent: Int,
        classAffinity: Boolean,
    ): Int {
        val weakness = weaknessBonusPercent.coerceIn(0, AdaptiveWeaknessBalance.WEAKNESS_CAP_PERCENT)
        val affinity = if (classAffinity) AdaptiveWeaknessBalance.CLASS_AFFINITY_PERCENT else 0
        return (AdaptiveWeaknessBalance.STANDARD_PERCENT + weakness + affinity)
            .coerceAtMost(AdaptiveWeaknessBalance.HARD_CAP_PERCENT)
    }

    /** Sum before the 120% hard cap. Used to show when that cap trimmed a bonus. */
    fun uncappedPercent(
        weaknessBonusPercent: Int,
        classAffinity: Boolean,
    ): Int {
        val weakness = weaknessBonusPercent.coerceAtLeast(0)
        val affinity = if (classAffinity) AdaptiveWeaknessBalance.CLASS_AFFINITY_PERCENT else 0
        return AdaptiveWeaknessBalance.STANDARD_PERCENT + weakness + affinity
    }

    /** PROPOSED hit damage. 100% combat is 1,000. The 120% cap is 1,200. */
    fun hitDamage(combatPercent: Int): Int {
        val capped = combatPercent.coerceIn(0, AdaptiveWeaknessBalance.HARD_CAP_PERCENT)
        return AdaptiveBoss.HP * capped / AdaptiveWeaknessBalance.STANDARD_PERCENT
    }
}
