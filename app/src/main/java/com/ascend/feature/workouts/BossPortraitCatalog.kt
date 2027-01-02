package com.ascend.feature.workouts

import androidx.annotation.DrawableRes
import com.ascend.R

/**
 * Proposed trial portrait mapping from Matt's portrait-map.json (trial_1..trial_20).
 * Resource names follow the gallery Android plan (`boss_zombie`, `boss_cursed_knight`).
 * Change a row here to swap a boss portrait; mythological entries are intentionally omitted.
 */
internal object BossPortraitCatalog {
    data class Entry(
        val trialId: String,
        val bossName: String,
        val sourceSvg: String,
        @DrawableRes val drawable: Int,
    )

    @DrawableRes
    val fallback: Int = R.drawable.boss_fallback

    val trials: List<Entry> =
        listOf(
            Entry("trial_1", "The Dormant", "svg/Zombie.svg", R.drawable.boss_zombie),
            Entry("trial_2", "The Hollow King", "svg/Shadow-King.svg", R.drawable.boss_shadow_king),
            Entry("trial_3", "The Chainbearer", "svg/Headless-Reaper.svg", R.drawable.boss_headless_reaper),
            Entry("trial_4", "The Weight of Yesterday", "svg/Golem.svg", R.drawable.boss_golem),
            Entry("trial_5", "Varkos", "svg/Gargoyle.svg", R.drawable.boss_gargoyle),
            Entry("trial_6", "The Iron Maw", "svg/Mimic.svg", R.drawable.boss_mimic),
            Entry("trial_7", "The Breathless", "svg/Banshee.svg", R.drawable.boss_banshee),
            Entry("trial_8", "The Shattered Knight", "svg/Cursed-Knight.svg", R.drawable.boss_cursed_knight),
            Entry("trial_9", "The Endless March", "svg/Giant-Centipede.svg", R.drawable.boss_giant_centipede),
            Entry("trial_10", "Malgrath", "svg/Dark-Mage.svg", R.drawable.boss_dark_mage),
            Entry("trial_11", "The Pale Executioner", "svg/Death-Incarnate.svg", R.drawable.boss_death_incarnate),
            Entry("trial_12", "The Thousand Hands", "svg/Many-Handed-God.svg", R.drawable.boss_many_handed_god),
            Entry("trial_13", "The Devourer", "svg/Slime-King.svg", R.drawable.boss_slime_king),
            Entry("trial_14", "The False Sovereign", "svg/Lich-King.svg", R.drawable.boss_lich_king),
            Entry("trial_15", "The Nameless One", "svg/Oculus.svg", R.drawable.boss_oculus),
            Entry("trial_16", "The Cathedral of Flesh", "svg/Living-Colossus.svg", R.drawable.boss_living_colossus),
            Entry("trial_17", "The Eclipsed Sun", "svg/Cosmic-Horror.svg", R.drawable.boss_cosmic_horror),
            Entry("trial_18", "The Architect", "svg/God-of-Time.svg", R.drawable.boss_god_of_time),
            Entry("trial_19", "The First Stoneborne", "svg/Celestial-Judge.svg", R.drawable.boss_celestial_judge),
            Entry("trial_20", "The Unbound", "svg/Fallen-Angel.svg", R.drawable.boss_fallen_angel),
        )

    fun entryForIndex(index: Int): Entry? = trials.getOrNull(index)

    @DrawableRes
    fun drawableForIndex(index: Int): Int = entryForIndex(index)?.drawable ?: fallback
}
