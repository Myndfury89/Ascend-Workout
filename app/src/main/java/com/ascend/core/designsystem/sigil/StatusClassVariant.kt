package com.ascend.core.designsystem.sigil

/**
 * The sigil identities the Status screen and the Ornate sigil render (moved out of prototype in
 * PR 5b). Neutral plus the seven classes — the three starters and the four Pathways classes
 * (Assassin, Fighter, Ranger, Guardian), each wired 1:1 to the [ClassKey] of the same name (PR 8).
 */
enum class StatusClassVariant(
    val displayName: String,
    val classTitle: String,
    val proficiencyName: String,
) {
    NEUTRAL("Unbound", "The Unawakened", "Potential"),
    BERSERKER("Berserker", "Breaker of Limits", "Force"),
    MONK("Monk", "Master of the Vessel", "Body Mastery"),
    MAGE("Mage", "Channeler of Vitality", "Energy Control"),
    ASSASSIN("Assassin", "Blade of the Instant", "Precision"),
    FIGHTER("Fighter", "Champion of the Round", "Combat Rhythm"),
    RANGER("Ranger", "Walker of the Long Road", "Pursuit"),
    GUARDIAN("Guardian", "Bulwark of the Line", "Fortitude"),
}
