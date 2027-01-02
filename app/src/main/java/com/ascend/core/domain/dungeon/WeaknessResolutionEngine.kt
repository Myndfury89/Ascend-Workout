package com.ascend.core.domain.dungeon

import com.ascend.core.domain.classes.ClassCatalog
import com.ascend.core.model.Workout

/**
 * Resolves optional weakness exploitation. Missing data never blocks victory.
 * Velocity never awards a bonus for going faster.
 */
object WeaknessResolutionEngine {
    fun evaluate(
        bossIndex: Int,
        workout: Workout,
        history: List<Workout>,
        now: Long,
        context: WeaknessEvalContext = WeaknessEvalContext(),
    ): WeaknessRecap {
        val profile = BossWeaknessCatalog.profileFor(bossIndex)
        val exploit = WeaknessExploitFinder.bestExploit(profile, workout, history, context.rewards)
        val affinity = classAffinity(context.classId, workout)
        val combat = CombatModifierCalculator.combatPercent(exploit?.combatBonusPercent ?: 0, affinity)
        val hits = WeaknessHitCollector.criticalHits(profile, workout, history, now, context.trial)
        val verified = verifiedPrSample(profile, workout, history, now)
        val prBonus = verified != null && prBonusAllowed(verified, context.rewards, workout.performedAt)
        val tier = tierFor(hits, exploit, prBonus)
        val feedback = CombatFeedbackResolver.resolve(hits, exploit, prBonus)
        val hitDamage = CombatModifierCalculator.hitDamage(combat)
        val alreadyCounted = workout.id in context.rewards.countedPrWorkoutIds
        val lifetime =
            context.rewards.lifetimePrCount + if (verified != null && !alreadyCounted) 1 else 0
        val markWorkout = context.rewards.recordMarkWorkouts[bossIndex]
        val hadMark = bossIndex in context.rewards.recordMarks
        val earnedNow = verified != null && (!hadMark || markWorkout == workout.id)
        return WeaknessRecap(
            headline = CombatFeedbackResolver.headline(feedback),
            exploit = exploit,
            combatEffect = effectLine(profile, exploit),
            combatPercent = combat,
            criticalHits = hits,
            tier = tier,
            hitDamage = hitDamage,
            verifiedPr = verified != null,
            prExerciseId = verified?.exerciseId,
            prMetric = verified?.metric,
            recordMarkEarned = earnedNow,
            hasRecordMark = hadMark || verified != null,
            lifetimePrCount = lifetime,
            feedback = feedback,
            classAffinity = affinity,
            overkill = CombatFeedbackResolver.overkill(hitDamage),
            weaknessEffect = exploit?.category ?: profile?.primary?.firstOrNull(),
            recordLine = CombatFeedbackResolver.recordLine(exploit),
            weaknessBonusPercent = exploit?.combatBonusPercent ?: 0,
        )
    }

    private fun effectLine(
        profile: BossWeaknessProfile?,
        exploit: WeaknessExploit?,
    ): String {
        val category = exploit?.category ?: return profile?.combatEffect ?: "A normal workout is enough."
        return WeaknessCombatEffects.name(category)
    }

    fun classAffinity(
        classId: String?,
        workout: Workout,
    ): Boolean {
        val definition = ClassCatalog.ALL.firstOrNull { it.id == classId } ?: return false
        val haystack =
            (listOf(workout.title) + workout.sets.map { it.exerciseName })
                .joinToString(" ")
                .lowercase()
        return definition.favoredWorkoutCategories.any { haystack.contains(it.lowercase()) }
    }

    fun cooldownKey(
        exerciseId: String,
        metric: MeasuredMetric,
    ): String = "$exerciseId:${metric.name}"

    private fun tierFor(
        hits: List<CriticalHitLine>,
        exploit: WeaknessExploit?,
        prBonus: Boolean,
    ): CriticalHitTier {
        val improved =
            exploit != null &&
                exploit.band != MicroProgressionBand.MAINTAIN &&
                exploit.band != MicroProgressionBand.VERIFIED_PR
        return when {
            prBonus -> CriticalHitTier.PERSONAL_RECORD
            improved -> CriticalHitTier.IMPROVED
            hits.isNotEmpty() -> CriticalHitTier.STANDARD
            else -> CriticalHitTier.NONE
        }
    }

    private fun prBonusAllowed(
        sample: ActivityPerformanceProfile,
        rewards: BossRewardState,
        performedAt: Long,
    ): Boolean {
        val last = rewards.lastPrBonusAt[cooldownKey(sample.exerciseId, sample.metric)]
        return !MicroProgressionEvaluator.cooldownActive(last, performedAt)
    }

    private fun verifiedPrSample(
        profile: BossWeaknessProfile?,
        workout: Workout,
        history: List<Workout>,
        now: Long,
    ): ActivityPerformanceProfile? {
        if (profile == null) return null
        val categories = (profile.primary + profile.secondary + listOfNotNull(profile.hidden)).toSet()
        return ActivityPerformanceProfiler.profiles(workout).firstOrNull { sample ->
            val category = WeaknessMetricMap.categoryFor(sample.metric)
            category != null &&
                category in categories &&
                isVerifiedPr(sample, history, workout.id, now)
        }
    }

    private fun isVerifiedPr(
        sample: ActivityPerformanceProfile,
        history: List<Workout>,
        workoutId: String,
        now: Long,
    ): Boolean {
        val baseline =
            PersonalBaselineCalculator.baseline(history, sample.exerciseId, sample.metric, now, workoutId)
        return MicroProgressionEvaluator.verifiedPersonalRecord(
            sample.value,
            baseline.lifetimePr,
            baseline.experience,
            sample.metric,
        )
    }
}
