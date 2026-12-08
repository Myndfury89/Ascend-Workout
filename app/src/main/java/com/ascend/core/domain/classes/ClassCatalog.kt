package com.ascend.core.domain.classes

import com.ascend.core.model.ActivityTags
import com.ascend.core.model.AttributeType
import com.ascend.core.model.ClassDefinition
import com.ascend.core.model.ClassPresentation

/**
 * The initial class definitions as **configurable seed data** — the single tunable
 * source of balancing defaults, kept out of the calculators. Rows whose ids are
 * absent are inserted into `class_definition`; existing rows are never overwritten.
 * The engine reads definitions from the repository and never branches on the class
 * id. Berserker, Monk, and Mage start awake (`startsAwake`); Assassin, Fighter, Ranger
 * and Guardian are seeded alongside them but stay Locked until a permanent per-user
 * awakening is recorded (Build affinity or an onboarding recommendation). Further
 * classes can be added here (or as DB rows) the same way. The four new classes use the
 * approved Option B attribute multipliers (`CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §6).
 */
object ClassCatalog {
    val BERSERKER =
        ClassDefinition(
            id = "berserker",
            name = "Berserker",
            classTitle = "Breaker of Limits",
            description = "Raw power expressed through heavy load and overload. Trains to move the immovable.",
            fitnessIdentity = "Powerful and muscular",
            favoredWorkoutCategories = listOf("Heavy resistance", "Compound strength", "Hypertrophy", "Loaded carries"),
            favoredTags = setOf(ActivityTags.HEAVY_STRENGTH, ActivityTags.HYPERTROPHY, ActivityTags.EXPLOSIVE),
            primaryAttributes = listOf(AttributeType.STRENGTH),
            secondaryAttributes = listOf(AttributeType.RECOVERY),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 1.50,
                    AttributeType.ENDURANCE to 0.75,
                    AttributeType.AGILITY to 0.70,
                    AttributeType.DISCIPLINE to 1.00,
                    AttributeType.RECOVERY to 1.10,
                ),
            uniqueProficiencyKey = "FORCE",
            uniqueProficiencyName = "Force",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "berserker",
                    frameVariantKey = "heavy",
                    accentTokenKey = "ember",
                    proficiencyIconKey = "force",
                    idleEffectKey = "forceful_pulse",
                    progressionEffectKey = "impact_slow",
                ),
            startsAwake = true,
        )

    val MONK =
        ClassDefinition(
            id = "monk",
            name = "Monk",
            classTitle = "Master of the Vessel",
            description = "Mastery of the body as the instrument — control, balance, and bodyweight command.",
            fitnessIdentity = "Skilled with bodyweight movement",
            favoredWorkoutCategories = listOf("Calisthenics", "Bodyweight strength", "Mobility", "Balance", "Core control"),
            favoredTags = setOf(ActivityTags.BODYWEIGHT, ActivityTags.MUSCULAR_ENDURANCE, ActivityTags.MOBILITY, ActivityTags.BALANCE),
            primaryAttributes = listOf(AttributeType.DISCIPLINE, AttributeType.AGILITY),
            secondaryAttributes = listOf(AttributeType.STRENGTH),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 1.25,
                    AttributeType.ENDURANCE to 1.00,
                    AttributeType.AGILITY to 1.20,
                    AttributeType.DISCIPLINE to 1.35,
                    AttributeType.RECOVERY to 1.10,
                ),
            uniqueProficiencyKey = "BODY_MASTERY",
            uniqueProficiencyName = "Body Mastery",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "monk",
                    frameVariantKey = "balanced",
                    accentTokenKey = "aqua",
                    proficiencyIconKey = "body_mastery",
                    idleEffectKey = "circular_calm",
                    progressionEffectKey = "sequential_controlled",
                ),
            startsAwake = true,
        )

    val MAGE =
        ClassDefinition(
            id = "mage",
            name = "Mage",
            classTitle = "Channeler of Vitality",
            description = "Endurance and energy systems — sustained output, breath, and recovery.",
            fitnessIdentity = "High endurance and cardio efficiency",
            favoredWorkoutCategories =
                listOf("Running", "Cycling", "Rowing", "Swimming", "Zone training", "Breathwork", "Sustained cardio"),
            favoredTags =
                setOf(
                    ActivityTags.STEADY_STATE_CARDIO,
                    ActivityTags.HIGH_INTENSITY_CARDIO,
                    ActivityTags.BREATH_CONTROL,
                    ActivityTags.RECOVERY,
                    ActivityTags.AQUATIC,
                ),
            primaryAttributes = listOf(AttributeType.ENDURANCE),
            secondaryAttributes = listOf(AttributeType.RECOVERY, AttributeType.DISCIPLINE),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 0.75,
                    AttributeType.ENDURANCE to 1.50,
                    AttributeType.AGILITY to 1.00,
                    AttributeType.DISCIPLINE to 1.15,
                    AttributeType.RECOVERY to 1.25,
                ),
            uniqueProficiencyKey = "ENERGY_CONTROL",
            uniqueProficiencyName = "Energy Control",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "mage",
                    frameVariantKey = "flowing",
                    accentTokenKey = "recovery",
                    proficiencyIconKey = "energy_control",
                    idleEffectKey = "energy_shimmer",
                    progressionEffectKey = "soft_continuous",
                ),
            startsAwake = true,
        )

    // Option B attribute multipliers are approved balancing data, not inline constants.
    @Suppress("MagicNumber")
    val ASSASSIN =
        ClassDefinition(
            id = "assassin",
            name = "Assassin",
            classTitle = "Blade of the Instant",
            description =
                "Speed and precision — explosive bursts, sharp footwork, and striking at the decisive moment.",
            fitnessIdentity = "Fast, explosive, and precise",
            favoredWorkoutCategories =
                listOf(
                    "Sprint intervals",
                    "Boxing",
                    "Agility drills",
                    "Footwork",
                    "Reaction work",
                    "Explosive calisthenics",
                ),
            favoredTags = setOf(ActivityTags.EXPLOSIVE, ActivityTags.HIGH_INTENSITY_CARDIO, ActivityTags.COMBAT),
            primaryAttributes = listOf(AttributeType.AGILITY),
            secondaryAttributes = listOf(AttributeType.DISCIPLINE),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 0.85,
                    AttributeType.ENDURANCE to 0.85,
                    AttributeType.AGILITY to 1.50,
                    AttributeType.DISCIPLINE to 1.30,
                    AttributeType.RECOVERY to 0.70,
                ),
            uniqueProficiencyKey = "PRECISION",
            uniqueProficiencyName = "Precision",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "assassin",
                    frameVariantKey = "sharp",
                    accentTokenKey = "nightshade",
                    proficiencyIconKey = "precision",
                    idleEffectKey = "flicker_edge",
                    progressionEffectKey = "snap_fast",
                ),
            startsAwake = false,
        )

    @Suppress("MagicNumber")
    val FIGHTER =
        ClassDefinition(
            id = "fighter",
            name = "Fighter",
            classTitle = "Champion of the Round",
            description =
                "The complete athlete — strength, conditioning, and combat rhythm trained together.",
            fitnessIdentity = "Balanced strength and conditioning",
            favoredWorkoutCategories =
                listOf(
                    "Mixed resistance training",
                    "Boxing or martial arts",
                    "Circuits",
                    "Conditioning",
                    "Functional strength",
                    "Balanced athletic development",
                ),
            favoredTags =
                setOf(
                    ActivityTags.HEAVY_STRENGTH,
                    ActivityTags.COMBAT,
                    ActivityTags.HIGH_INTENSITY_CARDIO,
                    ActivityTags.MUSCULAR_ENDURANCE,
                ),
            primaryAttributes = listOf(AttributeType.STRENGTH, AttributeType.ENDURANCE),
            secondaryAttributes = listOf(AttributeType.AGILITY),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 1.35,
                    AttributeType.ENDURANCE to 1.30,
                    AttributeType.AGILITY to 1.20,
                    AttributeType.DISCIPLINE to 0.85,
                    AttributeType.RECOVERY to 0.75,
                ),
            uniqueProficiencyKey = "COMBAT_RHYTHM",
            uniqueProficiencyName = "Combat Rhythm",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "fighter",
                    frameVariantKey = "versatile",
                    accentTokenKey = "steel",
                    proficiencyIconKey = "combat_rhythm",
                    idleEffectKey = "rhythmic_beat",
                    progressionEffectKey = "combo_sequence",
                ),
            startsAwake = false,
        )

    @Suppress("MagicNumber")
    val RANGER =
        ClassDefinition(
            id = "ranger",
            name = "Ranger",
            classTitle = "Walker of the Long Road",
            description =
                "Distance and terrain — steady endurance carried over long roads and uneven ground.",
            fitnessIdentity = "Durable distance endurance",
            favoredWorkoutCategories =
                listOf(
                    "Running",
                    "Hiking",
                    "Walking distance",
                    "Outdoor conditioning",
                    "Coordination",
                    "Steady-state endurance",
                ),
            favoredTags =
                setOf(ActivityTags.STEADY_STATE_CARDIO, ActivityTags.MUSCULAR_ENDURANCE, ActivityTags.BALANCE),
            primaryAttributes = listOf(AttributeType.ENDURANCE),
            secondaryAttributes = listOf(AttributeType.AGILITY),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 0.75,
                    AttributeType.ENDURANCE to 1.45,
                    AttributeType.AGILITY to 1.30,
                    AttributeType.DISCIPLINE to 0.95,
                    AttributeType.RECOVERY to 0.80,
                ),
            uniqueProficiencyKey = "PURSUIT",
            uniqueProficiencyName = "Pursuit",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "ranger",
                    frameVariantKey = "trail",
                    accentTokenKey = "jade",
                    proficiencyIconKey = "pursuit",
                    idleEffectKey = "drifting_trail",
                    progressionEffectKey = "long_continuous",
                ),
            startsAwake = false,
        )

    @Suppress("MagicNumber")
    val GUARDIAN =
        ClassDefinition(
            id = "guardian",
            name = "Guardian",
            classTitle = "Bulwark of the Line",
            description =
                "Strength that holds — loaded, controlled, and built to last through recovery and stability.",
            fitnessIdentity = "Strong, stable, and resilient",
            favoredWorkoutCategories =
                listOf(
                    "Loaded carries",
                    "Core stability",
                    "Controlled strength",
                    "Work capacity",
                    "Recovery consistency",
                    "Injury-conscious substitutions",
                ),
            favoredTags =
                setOf(
                    ActivityTags.HEAVY_STRENGTH,
                    ActivityTags.MUSCULAR_ENDURANCE,
                    ActivityTags.RECOVERY,
                    ActivityTags.BALANCE,
                ),
            primaryAttributes = listOf(AttributeType.STRENGTH),
            secondaryAttributes = listOf(AttributeType.RECOVERY, AttributeType.ENDURANCE),
            attributeMultipliers =
                mapOf(
                    AttributeType.STRENGTH to 1.40,
                    AttributeType.ENDURANCE to 1.25,
                    AttributeType.AGILITY to 0.70,
                    AttributeType.DISCIPLINE to 1.15,
                    AttributeType.RECOVERY to 1.35,
                ),
            uniqueProficiencyKey = "FORTITUDE",
            uniqueProficiencyName = "Fortitude",
            favoredClassXpMultiplier = 1.30,
            neutralClassXpMultiplier = 0.75,
            presentation =
                ClassPresentation(
                    statusThemeKey = "guardian",
                    frameVariantKey = "fortified",
                    accentTokenKey = "gold",
                    proficiencyIconKey = "fortitude",
                    idleEffectKey = "grounded_hold",
                    progressionEffectKey = "stacked_steady",
                ),
            startsAwake = false,
        )

    val ALL: List<ClassDefinition> = listOf(BERSERKER, MONK, MAGE, ASSASSIN, FIGHTER, RANGER, GUARDIAN)

    fun byId(id: String?): ClassDefinition? = ALL.firstOrNull { it.id == id }
}
