package com.ascend.core.domain.dungeon

import com.ascend.core.model.Workout

/** Per-exercise, per-metric baselines. Machine press stays separate from barbell bench. */
object PersonalBaselineCalculator {
    fun experience(comparableSessions: Int): ActivityExperience =
        when {
            comparableSessions <= AdaptiveWeaknessBalance.BEGINNER_MAX_SESSIONS -> ActivityExperience.BEGINNER
            comparableSessions <= AdaptiveWeaknessBalance.INTERMEDIATE_MAX_SESSIONS -> ActivityExperience.INTERMEDIATE
            else -> ActivityExperience.VETERAN
        }

    fun baseline(
        history: List<Workout>,
        exerciseId: String,
        metric: MeasuredMetric,
        now: Long,
        excludeWorkoutId: String? = null,
    ): PersonalBaseline {
        val samples =
            history
                .filter { it.isCompleted && it.id != excludeWorkoutId }
                .flatMap { ActivityPerformanceProfiler.profiles(it) }
                .filter { it.exerciseId == exerciseId && it.metric == metric }
                .sortedBy { it.performedAt }
        val values = samples.map { it.value }
        val recent28 = samples.filter { it.performedAt in (now - AdaptiveWeaknessBalance.WINDOW_28_DAYS_MS)..now }
        val recent90 = samples.filter { it.performedAt in (now - AdaptiveWeaknessBalance.WINDOW_90_DAYS_MS)..now }
        val provisional =
            values.take(AdaptiveWeaknessBalance.PROVISIONAL_SESSIONS).takeIf { it.isNotEmpty() }?.let(::median)
        return PersonalBaseline(
            exerciseId = exerciseId,
            metric = metric,
            experience = experience(samples.size),
            provisional = provisional,
            typical28Day = recent28.map { it.value }.takeIf { it.isNotEmpty() }?.let(::median) ?: provisional,
            trend90Day = recent90.map { it.value }.takeIf { it.isNotEmpty() }?.let(::median),
            lifetimePr = values.maxOrNull(),
            comparableSessions = samples.size,
        )
    }

    fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        return (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2.0
    }
}
