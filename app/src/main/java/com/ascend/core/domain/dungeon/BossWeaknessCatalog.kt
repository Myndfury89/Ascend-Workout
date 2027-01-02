package com.ascend.core.domain.dungeon

/**
 * PROPOSED weakness assignments for the 20 trial bosses.
 * Combinations are thematic only. No boss is bound to an exercise discipline.
 */
object BossWeaknessCatalog {
    val profiles: List<BossWeaknessProfile>
        get() = AdaptiveBoss.names.mapIndexed { index, name -> proposed(index, name) }

    fun profileFor(bossIndex: Int): BossWeaknessProfile? = profiles.getOrNull(bossIndex)

    fun panelText(bossIndex: Int): String {
        val profile = profileFor(bossIndex) ?: return "Any training"
        return profile.primary.joinToString(" · ") { label(it) }
    }

    fun label(category: WeaknessCategory): String =
        when (category) {
            WeaknessCategory.POWER -> "Power"
            WeaknessCategory.ENDURANCE -> "Endurance"
            WeaknessCategory.VELOCITY -> "Velocity"
            WeaknessCategory.PRECISION -> "Precision"
            WeaknessCategory.RESILIENCE -> "Resilience"
            WeaknessCategory.DISCIPLINE -> "Discipline"
            WeaknessCategory.EVOLUTION -> "Evolution"
        }

    private fun proposed(
        index: Int,
        name: String,
    ): BossWeaknessProfile {
        val row = ROWS[index]
        return BossWeaknessProfile(
            bossIndex = index,
            bossName = name,
            primary = listOf(row.primaryA, row.primaryB),
            secondary = row.secondary,
            hidden = row.hidden,
            combatEffect = row.effect,
        )
    }

    private data class Row(
        val primaryA: WeaknessCategory,
        val primaryB: WeaknessCategory,
        val secondary: WeaknessCategory,
        val hidden: WeaknessCategory?,
        val effect: String,
    )

    private val ROWS =
        listOf(
            Row(
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.EVOLUTION,
                "Held pace cracks the sleeping guard.",
            ),
            Row(
                WeaknessCategory.POWER,
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.DISCIPLINE,
                null,
                "Steady force splits the hollow crown.",
            ),
            Row(
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.POWER,
                WeaknessCategory.PRECISION,
                "Repeated clean work loosens the chain.",
            ),
            Row(
                WeaknessCategory.POWER,
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.EVOLUTION,
                null,
                "Carrying today's load lightens yesterday's weight.",
            ),
            Row(
                WeaknessCategory.PRECISION,
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.DISCIPLINE,
                null,
                "Controlled sets find the gap in the stone hide.",
            ),
            Row(
                WeaknessCategory.POWER,
                WeaknessCategory.PRECISION,
                WeaknessCategory.ENDURANCE,
                null,
                "Measured strength springs the iron jaw.",
            ),
            Row(
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.VELOCITY,
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.DISCIPLINE,
                "A finished session steals the breath back.",
            ),
            Row(
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.POWER,
                WeaknessCategory.PRECISION,
                null,
                "Staying with the work splits the broken plate.",
            ),
            Row(
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.VELOCITY,
                null,
                "Showing up again slows the endless march.",
            ),
            Row(
                WeaknessCategory.PRECISION,
                WeaknessCategory.EVOLUTION,
                WeaknessCategory.POWER,
                null,
                "A cleaner session unravels the dark working.",
            ),
            Row(
                WeaknessCategory.PRECISION,
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.VELOCITY,
                WeaknessCategory.POWER,
                "Consistent form turns the pale blade aside.",
            ),
            Row(
                WeaknessCategory.PRECISION,
                WeaknessCategory.POWER,
                WeaknessCategory.EVOLUTION,
                null,
                "Ordered sets slip the thousand-handed grip.",
            ),
            Row(
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.POWER,
                WeaknessCategory.DISCIPLINE,
                null,
                "A full session starves the devouring mass.",
            ),
            Row(
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.EVOLUTION,
                WeaknessCategory.PRECISION,
                null,
                "Kept practice exposes the false crown.",
            ),
            Row(
                WeaknessCategory.EVOLUTION,
                WeaknessCategory.PRECISION,
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.ENDURANCE,
                "A measured gain names what had no name.",
            ),
            Row(
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.POWER,
                null,
                "Finishing the work holds the flesh cathedral.",
            ),
            Row(
                WeaknessCategory.VELOCITY,
                WeaknessCategory.ENDURANCE,
                WeaknessCategory.EVOLUTION,
                null,
                // PROPOSED Velocity effect. Distinct from the CRITICAL HIT recap label.
                "Swift strikes slip past the eclipsed guard.",
            ),
            Row(
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.PRECISION,
                WeaknessCategory.EVOLUTION,
                null,
                "Repeated structure jams the architect's measure.",
            ),
            Row(
                WeaknessCategory.POWER,
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.RESILIENCE,
                WeaknessCategory.EVOLUTION,
                "Honest work answers the first stoneborne.",
            ),
            Row(
                WeaknessCategory.EVOLUTION,
                WeaknessCategory.DISCIPLINE,
                WeaknessCategory.ENDURANCE,
                null,
                "Any finished path is enough to unbind the last trial.",
            ),
        )
}
