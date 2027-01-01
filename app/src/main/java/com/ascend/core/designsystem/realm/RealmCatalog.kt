@file:Suppress("MaxLineLength")

package com.ascend.core.designsystem.realm

import com.ascend.R

/** Configurable realm thresholds. Ashen stays at level 1; later values must stay ascending. */
data class RealmThresholds(
    val thornwatch: Int = 10,
    val frostspire: Int = 20,
    val emberfall: Int = 35,
    val shatteredVeil: Int = 50,
    val crownOfDawn: Int = 75,
) {
    fun sanitized(): RealmThresholds {
        val t = thornwatch.coerceAtLeast(2)
        val f = frostspire.coerceAtLeast(t + 1)
        val e = emberfall.coerceAtLeast(f + 1)
        val v = shatteredVeil.coerceAtLeast(e + 1)
        val d = crownOfDawn.coerceAtLeast(v + 1)
        return RealmThresholds(t, f, e, v, d)
    }
}

enum class RealmId {
    ASHEN,
    THORNWATCH,
    FROSTSPIRE,
    EMBERFALL,
    VEIL,
    DAWN,
}

data class RealmDefinition(
    val id: RealmId,
    val displayName: String,
    val theme: String,
    val unlockLine: String,
    val minLevel: Int,
    val art: Int,
    val ashenLayers: Boolean = false,
)

enum class RealmBackgroundMode {
    AUTOMATIC,
    CHOSEN,
    ROTATION,
}

object RealmCatalog {
    fun realms(thresholds: RealmThresholds = RealmThresholds()): List<RealmDefinition> {
        val t = thresholds.sanitized()
        return listOf(
            RealmDefinition(
                RealmId.ASHEN,
                "Ashen Grounds",
                "Desolation and beginnings",
                "From desolation, your ascension begins.",
                1,
                R.drawable.realm_ashen,
                ashenLayers = true,
            ),
            RealmDefinition(
                RealmId.THORNWATCH,
                "Thornwatch",
                "Growth and renewal",
                "New growth takes root where the ruins stood.",
                t.thornwatch,
                R.drawable.realm_thornwatch,
            ),
            RealmDefinition(
                RealmId.FROSTSPIRE,
                "Frostspire",
                "Discipline and endurance",
                "Through discipline, you have endured.",
                t.frostspire,
                R.drawable.realm_frostspire,
            ),
            RealmDefinition(
                RealmId.EMBERFALL,
                "Emberfall",
                "Strength and determination",
                "Strength is forged in the fire you chose to face.",
                t.emberfall,
                R.drawable.realm_emberfall,
            ),
            RealmDefinition(
                RealmId.VEIL,
                "Shattered Veil",
                "Transcendence",
                "Beyond the shattered veil, you begin to transcend.",
                t.shatteredVeil,
                R.drawable.realm_veil,
            ),
            RealmDefinition(
                RealmId.DAWN,
                "Crown of Dawn",
                "Ascension and mastery",
                "Mastery rises with the dawn.",
                t.crownOfDawn,
                R.drawable.realm_dawn,
            ),
        )
    }

    fun realmForLevel(
        level: Int,
        thresholds: RealmThresholds = RealmThresholds(),
    ): RealmDefinition = realms(thresholds).last { level >= it.minLevel }

    fun unlocked(
        highestLevel: Int,
        thresholds: RealmThresholds = RealmThresholds(),
    ): List<RealmDefinition> = realms(thresholds).filter { highestLevel >= it.minLevel || it.minLevel <= 1 }

    fun newlyUnlocked(
        previousHighest: Int,
        newHighest: Int,
        thresholds: RealmThresholds = RealmThresholds(),
    ): List<RealmDefinition> {
        if (newHighest <= previousHighest) return emptyList()
        return realms(thresholds).filter { it.minLevel > 1 && previousHighest < it.minLevel && newHighest >= it.minLevel }
    }
}
