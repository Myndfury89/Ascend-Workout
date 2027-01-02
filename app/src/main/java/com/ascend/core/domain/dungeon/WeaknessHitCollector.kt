package com.ascend.core.domain.dungeon

import com.ascend.core.model.Workout

internal object WeaknessHitCollector {
    private const val PERCENT = 100.0

    fun criticalHits(
        profile: BossWeaknessProfile?,
        workout: Workout,
        history: List<Workout>,
        now: Long,
        trial: BossTrial?,
    ): List<CriticalHitLine> {
        val hits = mutableListOf<CriticalHitLine>()
        trial?.goal?.let { goal ->
            goalHit(workout, goal)?.let(hits::add)
        }
        hits += baselineHits(workout, history, now)
        if (profile != null && hits.isEmpty()) {
            hits += weaknessHits(profile, workout, history, now)
        }
        return hits.distinctBy { "${it.label}:${it.metric}:${it.unit}" }
    }

    private fun goalHit(
        workout: Workout,
        goal: BossGoal,
    ): CriticalHitLine? {
        val actual = measuredGoalValue(workout, goal)
        if (actual == null || actual < goal.target) return null
        val over = if (goal.target <= 0.0) 0.0 else ((actual - goal.target) / goal.target) * PERCENT
        return CriticalHitLine("To defeat", goal.name, goal.target, actual, over.coerceAtLeast(0.0), goal.unit)
    }

    private fun measuredGoalValue(
        workout: Workout,
        goal: BossGoal,
    ): Double? {
        val samples = ActivityPerformanceProfiler.profiles(workout).filter { it.exerciseId == goal.exercise }
        val metric =
            when {
                goal.unit.startsWith("distance") -> MeasuredMetric.DISTANCE_METERS
                goal.unit == "seconds" -> MeasuredMetric.DURATION_SECONDS
                goal.unit == "reps" -> MeasuredMetric.REPS
                else -> null
            } ?: return null
        return samples.firstOrNull { it.metric == metric }?.value
    }

    private fun baselineHits(
        workout: Workout,
        history: List<Workout>,
        now: Long,
    ): List<CriticalHitLine> =
        ActivityPerformanceProfiler.profiles(workout).mapNotNull { sample ->
            if (sample.metric == MeasuredMetric.PACE_METERS_PER_SECOND) return@mapNotNull null
            val baseline =
                PersonalBaselineCalculator.baseline(history, sample.exerciseId, sample.metric, now, workout.id)
            val goal = baseline.typical28Day ?: return@mapNotNull null
            if (sample.value < goal) return@mapNotNull null
            val over = if (goal <= 0.0) 0.0 else ((sample.value - goal) / goal) * PERCENT
            val category = WeaknessMetricMap.categoryFor(sample.metric)
            CriticalHitLine(
                category?.let(BossWeaknessCatalog::label) ?: "Baseline",
                sample.exerciseName,
                goal,
                sample.value,
                over.coerceAtLeast(0.0),
                WeaknessMetricMap.unitLabel(sample.metric),
            )
        }

    private fun weaknessHits(
        profile: BossWeaknessProfile,
        workout: Workout,
        history: List<Workout>,
        now: Long,
    ): List<CriticalHitLine> {
        val categories = (profile.primary + profile.secondary + listOfNotNull(profile.hidden)).toSet()
        return ActivityPerformanceProfiler.profiles(workout).mapNotNull { sample ->
            val category = WeaknessMetricMap.categoryFor(sample.metric) ?: return@mapNotNull null
            if (category !in categories) return@mapNotNull null
            val baseline =
                PersonalBaselineCalculator.baseline(history, sample.exerciseId, sample.metric, now, workout.id)
            val goal = baseline.typical28Day ?: return@mapNotNull null
            if (sample.value < goal) return@mapNotNull null
            val over = if (goal <= 0.0) 0.0 else ((sample.value - goal) / goal) * PERCENT
            CriticalHitLine(
                BossWeaknessCatalog.label(category),
                sample.exerciseName,
                goal,
                sample.value,
                over.coerceAtLeast(0.0),
                WeaknessMetricMap.unitLabel(sample.metric),
            )
        }
    }
}
