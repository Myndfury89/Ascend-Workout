@file:Suppress("MagicNumber", "LongParameterList", "MaxLineLength")

package com.ascend.core.designsystem.textanim

/** The 25 reusable Stoneborne text effects from the approved laboratory. */
enum class StoneborneEffect(
    val id: String,
    val displayName: String,
) {
    TYPEWRITER("TXT-001", "Typewriter"),
    GLYPH_DECODE("TXT-002", "Glyph Decode"),
    IMPACT("TXT-003", "Impact"),
    LIGHT_SWEEP("TXT-004", "Light Sweep"),
    TRACKING_REVEAL("TXT-005", "Tracking Reveal"),
    PARTICLE_ASSEMBLY("TXT-006", "Particle Assembly"),
    DISINTEGRATION("TXT-007", "Disintegration"),
    FLOATING_NUMBERS("TXT-008", "Floating Numbers"),
    COUNTER_ROLL("TXT-009", "Counter Roll"),
    SLASH_REVEAL("TXT-010", "Slash Reveal"),
    SHOCKWAVE("TXT-011", "Shockwave"),
    GLITCH("TXT-012", "Glitch"),
    BREATHING("TXT-013", "Breathing"),
    EMBER_BURN("TXT-014", "Ember Burn"),
    FRACTURE("TXT-015", "Fracture"),
    RUNE_REVEAL("TXT-016", "Rune Reveal"),
    ENERGY_ABSORPTION("TXT-017", "Energy Absorption"),
    METALLIC_FORGE("TXT-018", "Metallic Forge"),
    SHADOW_ECHO("TXT-019", "Shadow Echo"),
    CINEMATIC_REVEAL("TXT-020", "Cinematic Reveal"),
    VERTICAL_SLAM("TXT-021", "Vertical Slam"),
    LIQUID_FILL("TXT-022", "Liquid Fill"),
    AURA_PULSE("TXT-023", "Aura Pulse"),
    SPATIAL_COLLAPSE("TXT-024", "Spatial Collapse"),
    AFTERIMAGE("TXT-025", "Afterimage"),
}

enum class StoneborneClassPreset(
    val id: String,
    val displayName: String,
    val primary: StoneborneEffect,
    val accentArgb: Long,
) {
    UNBOUND("UNBOUND", "Unbound", StoneborneEffect.CINEMATIC_REVEAL, 0xFF8AA0B8),
    BERSERKER("BERSERKER", "Berserker", StoneborneEffect.FRACTURE, 0xFFF9744F),
    MONK("MONK", "Monk", StoneborneEffect.BREATHING, 0xFFE8A33D),
    MAGE("MAGE", "Mage", StoneborneEffect.RUNE_REVEAL, 0xFF7C5CFF),
    ASSASSIN("ASSASSIN", "Assassin", StoneborneEffect.SLASH_REVEAL, 0xFFD10D8B),
    FIGHTER("FIGHTER", "Fighter", StoneborneEffect.IMPACT, 0xFFE8735A),
    RANGER("RANGER", "Ranger", StoneborneEffect.TRACKING_REVEAL, 0xFF7EC46B),
    GUARDIAN("GUARDIAN", "Guardian", StoneborneEffect.VERTICAL_SLAM, 0xFF62B6E8),
}

enum class StoneborneTier { S, A, B, C, D }

/**
 * Event sequences from the laboratory. [connectedInApp] is true only when a live
 * Ascend screen currently presents this beat with real data.
 */
enum class StoneborneEvent(
    val id: String,
    val priority: Int?,
    val title: String,
    val effect: StoneborneEffect,
    val tier: StoneborneTier,
    val durationMs: Int,
    val connectedInApp: Boolean,
    val unconnectedReason: String? = null,
) {
    LEVEL_UP("EVT-LEVEL-UP", 1, "LEVEL UP", StoneborneEffect.SHOCKWAVE, StoneborneTier.A, 2500, true),
    XP_GAIN("EVT-XP", 2, "+XP", StoneborneEffect.COUNTER_ROLL, StoneborneTier.C, 1400, true),
    CLASS_ASSIGNED("EVT-CLASS-ASSIGNED", 3, "CLASS ASSIGNED", StoneborneEffect.TRACKING_REVEAL, StoneborneTier.S, 4200, true),
    CLASS_NAME("EVT-CLASS-NAME", 4, "CLASS", StoneborneEffect.SLASH_REVEAL, StoneborneTier.S, 4600, true),
    PERSONAL_BEST(
        "EVT-PERSONAL-BEST",
        5,
        "PERSONAL BEST",
        StoneborneEffect.METALLIC_FORGE,
        StoneborneTier.B,
        2000,
        false,
        "The app has no personal-record tracker yet.",
    ),
    WORKOUT_COMPLETE("EVT-WORKOUT-COMPLETE", 6, "TRAINING COMPLETE", StoneborneEffect.TRACKING_REVEAL, StoneborneTier.A, 3390, true),
    QUEST_COMPLETE("EVT-QUEST-COMPLETE", 7, "QUEST COMPLETE", StoneborneEffect.LIGHT_SWEEP, StoneborneTier.B, 1800, true),
    STAT_INCREASE("EVT-STAT-INCREASE", 8, "STAT INCREASE", StoneborneEffect.VERTICAL_SLAM, StoneborneTier.C, 1900, true),
    TRAINING_HISTORY(
        "EVT-TRAINING-HISTORY",
        9,
        "TRAINING HISTORY DETECTED",
        StoneborneEffect.GLYPH_DECODE,
        StoneborneTier.S,
        7200,
        false,
        "Historical workout sync is not implemented.",
    ),
    BOSS_ENCOUNTER(
        "EVT-BOSS-ENCOUNTER",
        10,
        "BOSS ENCOUNTER",
        StoneborneEffect.GLITCH,
        StoneborneTier.A,
        3600,
        false,
        "Boss encounters are not a production feature on main.",
    ),
    BOSS_DEFEATED(
        "EVT-BOSS-DEFEATED",
        11,
        "BOSS DEFEATED",
        StoneborneEffect.DISINTEGRATION,
        StoneborneTier.A,
        3000,
        false,
        "Boss encounters are not a production feature on main.",
    ),
    ASCENDED("EVT-ASCENDED", 12, "YOU HAVE ASCENDED", StoneborneEffect.SPATIAL_COLLAPSE, StoneborneTier.S, 4500, true),
    NEW_RECORD("EVT-NEW-RECORD", null, "NEW RECORD", StoneborneEffect.FRACTURE, StoneborneTier.B, 2000, false, "No record tracker."),
    SET_COMPLETE(
        "EVT-SET-COMPLETE",
        null,
        "SET COMPLETE",
        StoneborneEffect.IMPACT,
        StoneborneTier.C,
        900,
        false,
        "Set logging stays immediate so workout entry remains responsive.",
    ),
    CRITICAL_HIT("EVT-CRITICAL-HIT", null, "CRITICAL HIT", StoneborneEffect.IMPACT, StoneborneTier.C, 1100, false, "No combat HUD."),
    DUNGEON_CLEARED(
        "EVT-DUNGEON-CLEARED",
        null,
        "DUNGEON CLEARED",
        StoneborneEffect.AURA_PULSE,
        StoneborneTier.A,
        3000,
        false,
        "Dungeon play is a debug prototype only.",
    ),
    ACHIEVEMENT(
        "EVT-ACHIEVEMENT",
        null,
        "ACHIEVEMENT UNLOCKED",
        StoneborneEffect.GLYPH_DECODE,
        StoneborneTier.B,
        2200,
        false,
        "No achievements UI.",
    ),
    STREAK(
        "EVT-STREAK",
        null,
        "STREAK",
        StoneborneEffect.EMBER_BURN,
        StoneborneTier.B,
        2000,
        false,
        "Streak is shown on Status without this cinematic.",
    ),
    CALCULATING_XP(
        "EVT-CALC-XP",
        null,
        "CALCULATING EXPERIENCE",
        StoneborneEffect.GLYPH_DECODE,
        StoneborneTier.B,
        2400,
        false,
        "No historical sync.",
    ),
    VICTORY("EVT-VICTORY", null, "VICTORY", StoneborneEffect.CINEMATIC_REVEAL, StoneborneTier.A, 2600, false, "No victory screen."),
    RETURN_STRONGER(
        "EVT-RETURN-STRONGER",
        null,
        "RETURN STRONGER",
        StoneborneEffect.EMBER_BURN,
        StoneborneTier.B,
        2600,
        false,
        "No defeat loop.",
    ),
    ;

    companion object {
        val priorityTwelve: List<StoneborneEvent> = entries.filter { it.priority != null }.sortedBy { it.priority }
    }
}

fun classPresetFor(classId: String?): StoneborneClassPreset =
    when (classId?.lowercase()) {
        "berserker" -> StoneborneClassPreset.BERSERKER
        "monk" -> StoneborneClassPreset.MONK
        "mage", "magician" -> StoneborneClassPreset.MAGE
        "assassin" -> StoneborneClassPreset.ASSASSIN
        "fighter" -> StoneborneClassPreset.FIGHTER
        "ranger" -> StoneborneClassPreset.RANGER
        "guardian" -> StoneborneClassPreset.GUARDIAN
        else -> StoneborneClassPreset.UNBOUND
    }
