package com.ascend.core.domain.training.ranking

import com.ascend.core.model.ActivityTags
import com.ascend.core.model.ClassProgressionPreference
import com.ascend.core.model.ProgressionDimension
import com.ascend.core.model.ProgressionRecommendationType

/**
 * The initial class progression preferences as **configurable seed data**. Ranking reads a
 * preference; it never branches on a class id. Adding a class means adding a row here (or,
 * later, a DB entry), with no change to the ranker.
 */
object ClassProgressionPreferenceCatalog {
    val BERSERKER =
        ClassProgressionPreference(
            classId = "berserker",
            // Load first, then strength-oriented reps, compound sets, longer rest, PR opportunities.
            favoredDimensions =
                listOf(
                    ProgressionDimension.LOAD,
                    ProgressionDimension.EXTERNAL_LOAD,
                    ProgressionDimension.REPS,
                    ProgressionDimension.SETS,
                    ProgressionDimension.REST,
                ),
            // Heavy compound work should keep its rest — don't favour cutting it.
            discouragedRecommendationTypes = setOf(ProgressionRecommendationType.REDUCE_REST),
            favoredTags = setOf(ActivityTags.HEAVY_STRENGTH, ActivityTags.HYPERTROPHY),
            rewardModifier = 1.0,
        )

    val MONK =
        ClassProgressionPreference(
            classId = "monk",
            favoredDimensions =
                listOf(
                    ProgressionDimension.REPS,
                    ProgressionDimension.VARIATION,
                    ProgressionDimension.ASSISTANCE,
                    ProgressionDimension.TEMPO,
                    ProgressionDimension.RANGE_OF_MOTION,
                    ProgressionDimension.SETS,
                    ProgressionDimension.REST,
                ),
            favoredTags = setOf(ActivityTags.BODYWEIGHT, ActivityTags.MOBILITY, ActivityTags.BALANCE),
            rewardModifier = 1.0,
        )

    val MAGE =
        ClassProgressionPreference(
            classId = "mage",
            favoredDimensions =
                listOf(
                    ProgressionDimension.CARDIO_DURATION,
                    ProgressionDimension.CARDIO_PACE,
                    ProgressionDimension.CARDIO_DISTANCE,
                    ProgressionDimension.CARDIO_INTERVAL,
                    ProgressionDimension.REST,
                ),
            favoredTags =
                setOf(
                    ActivityTags.STEADY_STATE_CARDIO,
                    ActivityTags.HIGH_INTENSITY_CARDIO,
                    ActivityTags.BREATH_CONTROL,
                    ActivityTags.RECOVERY,
                ),
            rewardModifier = 1.0,
        )

    val ASSASSIN =
        ClassProgressionPreference(
            classId = "assassin",
            // Explosive intervals and pace work first, then rep/variation volume and controlled tempo/rest.
            favoredDimensions =
                listOf(
                    ProgressionDimension.CARDIO_INTERVAL,
                    ProgressionDimension.CARDIO_PACE,
                    ProgressionDimension.REPS,
                    ProgressionDimension.VARIATION,
                    ProgressionDimension.TEMPO,
                    ProgressionDimension.REST,
                ),
            favoredTags = setOf(ActivityTags.EXPLOSIVE, ActivityTags.HIGH_INTENSITY_CARDIO, ActivityTags.COMBAT),
            rewardModifier = 1.0,
        )

    val FIGHTER =
        ClassProgressionPreference(
            classId = "fighter",
            // Balanced strength + conditioning: load and rep volume, sets, interval conditioning, variety.
            favoredDimensions =
                listOf(
                    ProgressionDimension.LOAD,
                    ProgressionDimension.REPS,
                    ProgressionDimension.SETS,
                    ProgressionDimension.CARDIO_INTERVAL,
                    ProgressionDimension.VARIATION,
                    ProgressionDimension.REST,
                ),
            favoredTags =
                setOf(
                    ActivityTags.HEAVY_STRENGTH,
                    ActivityTags.COMBAT,
                    ActivityTags.HIGH_INTENSITY_CARDIO,
                    ActivityTags.MUSCULAR_ENDURANCE,
                ),
            rewardModifier = 1.0,
        )

    val RANGER =
        ClassProgressionPreference(
            classId = "ranger",
            // Distance and duration over terrain, incline, pace, then muscular-endurance rep volume.
            favoredDimensions =
                listOf(
                    ProgressionDimension.CARDIO_DISTANCE,
                    ProgressionDimension.CARDIO_DURATION,
                    ProgressionDimension.CARDIO_INCLINE,
                    ProgressionDimension.CARDIO_PACE,
                    ProgressionDimension.REPS,
                ),
            favoredTags =
                setOf(ActivityTags.STEADY_STATE_CARDIO, ActivityTags.MUSCULAR_ENDURANCE, ActivityTags.BALANCE),
            rewardModifier = 1.0,
        )

    val GUARDIAN =
        ClassProgressionPreference(
            classId = "guardian",
            // Loaded, controlled strength that keeps its rest — favour load/sets/tempo, discourage cutting rest.
            favoredDimensions =
                listOf(
                    ProgressionDimension.LOAD,
                    ProgressionDimension.EXTERNAL_LOAD,
                    ProgressionDimension.SETS,
                    ProgressionDimension.TEMPO,
                    ProgressionDimension.REST,
                ),
            discouragedRecommendationTypes = setOf(ProgressionRecommendationType.REDUCE_REST),
            favoredTags =
                setOf(
                    ActivityTags.HEAVY_STRENGTH,
                    ActivityTags.MUSCULAR_ENDURANCE,
                    ActivityTags.RECOVERY,
                    ActivityTags.BALANCE,
                ),
            rewardModifier = 1.0,
        )

    val ALL: List<ClassProgressionPreference> = listOf(BERSERKER, MONK, MAGE, ASSASSIN, FIGHTER, RANGER, GUARDIAN)

    fun byId(classId: String?): ClassProgressionPreference? = ALL.firstOrNull { it.classId == classId }
}
