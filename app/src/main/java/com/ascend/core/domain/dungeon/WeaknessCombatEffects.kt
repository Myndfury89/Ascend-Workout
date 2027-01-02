package com.ascend.core.domain.dungeon

/** PROPOSED weakness combat effects shown under the feedback announcement. */
object WeaknessCombatEffects {
    fun name(category: WeaknessCategory): String =
        when (category) {
            WeaknessCategory.POWER -> "Armor Break"
            WeaknessCategory.ENDURANCE -> "Guard Break"
            WeaknessCategory.VELOCITY -> "Swift Strikes"
            WeaknessCategory.PRECISION -> "True Strike"
            WeaknessCategory.RESILIENCE -> "Unyielding"
            WeaknessCategory.DISCIPLINE -> "Momentum"
            WeaknessCategory.EVOLUTION -> "Breakthrough"
        }
}
