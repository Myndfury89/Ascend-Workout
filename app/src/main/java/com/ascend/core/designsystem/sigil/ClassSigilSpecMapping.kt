package com.ascend.core.designsystem.sigil

/** The class key for a prototype variant (same names; Neutral = no class). */
fun StatusClassVariant.classKey(): ClassKey =
    when (this) {
        StatusClassVariant.NEUTRAL -> ClassKey.NEUTRAL
        StatusClassVariant.BERSERKER -> ClassKey.BERSERKER
        StatusClassVariant.MONK -> ClassKey.MONK
        StatusClassVariant.MAGE -> ClassKey.MAGE
        StatusClassVariant.ASSASSIN -> ClassKey.ASSASSIN
        StatusClassVariant.FIGHTER -> ClassKey.FIGHTER
        StatusClassVariant.RANGER -> ClassKey.RANGER
        StatusClassVariant.GUARDIAN -> ClassKey.GUARDIAN
    }

/** The data-driven sigil spec (geometry + palette) for a prototype variant. */
fun StatusClassVariant.sigilSpec(): ClassSigilSpec = ClassSigilCatalog.of(classKey())

/**
 * The prototype variant with the same name as a [ClassKey]. All seven classes now have one (PR 8);
 * only out-of-band keys would be null.
 */
fun ClassKey.prototypeVariantOrNull(): StatusClassVariant? =
    when (this) {
        ClassKey.NEUTRAL -> StatusClassVariant.NEUTRAL
        ClassKey.BERSERKER -> StatusClassVariant.BERSERKER
        ClassKey.MONK -> StatusClassVariant.MONK
        ClassKey.MAGE -> StatusClassVariant.MAGE
        ClassKey.ASSASSIN -> StatusClassVariant.ASSASSIN
        ClassKey.FIGHTER -> StatusClassVariant.FIGHTER
        ClassKey.RANGER -> StatusClassVariant.RANGER
        ClassKey.GUARDIAN -> StatusClassVariant.GUARDIAN
    }

/**
 * The prototype variant that carries a [ClassKey] through [OrnateSigilState]. Every class now maps
 * to its own variant; NEUTRAL remains the fallback for any key without one. The renderer still reads
 * [OrnateSigilState.classKey] for all class-specific drawing.
 */
fun ClassKey.statusVariant(): StatusClassVariant = prototypeVariantOrNull() ?: StatusClassVariant.NEUTRAL
