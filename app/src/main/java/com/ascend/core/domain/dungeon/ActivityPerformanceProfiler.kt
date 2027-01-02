package com.ascend.core.domain.dungeon

import com.ascend.core.model.Workout
import com.ascend.core.model.WorkoutSet

/**
 * Reads only metrics that exist on Training Grounds and manual logs.
 * Duration never invents reps, rounds, range of motion, resistance, or technique.
 */
object ActivityPerformanceProfiler {
    fun tier(workout: Workout): PerformanceDataTier {
        val detailed =
            workout.sets.any { set ->
                (set.reps ?: 0) > 0 || (set.weight ?: 0.0) > 0.0 || (set.distance ?: 0.0) > 0.0
            }
        return if (detailed) PerformanceDataTier.DETAILED else PerformanceDataTier.BASIC
    }

    fun profiles(workout: Workout): List<ActivityPerformanceProfile> {
        val tier = tier(workout)
        return workout.sets.groupBy { it.exerciseId }.flatMap { (exerciseId, sets) ->
            samplesForExercise(exerciseId, sets, workout.performedAt, tier)
        }
    }

    const val ADVANCED_AVAILABLE = false

    private fun samplesForExercise(
        exerciseId: String,
        sets: List<WorkoutSet>,
        performedAt: Long,
        tier: PerformanceDataTier,
    ): List<ActivityPerformanceProfile> {
        val name = sets.first().exerciseName
        val out = mutableListOf<ActivityPerformanceProfile>()
        val reps = sets.mapNotNull { it.reps?.takeIf { reps -> reps > 0 } }.sum()
        if (reps > 0) {
            out += ActivityPerformanceProfile(exerciseId, name, MeasuredMetric.REPS, reps.toDouble(), performedAt, tier)
        }
        val loads = sets.mapNotNull { it.weight?.takeIf { weight -> weight > 0.0 } }
        if (loads.isNotEmpty()) {
            out += ActivityPerformanceProfile(exerciseId, name, MeasuredMetric.LOAD, loads.average(), performedAt, tier)
        }
        addVolume(out, VolumeSample(exerciseId, name, sets, performedAt, tier))
        val meters = sets.mapNotNull { set -> set.distance?.let { DistanceNormalizer.toMeters(it, set.unit) } }.sum()
        if (meters > 0.0) {
            out +=
                ActivityPerformanceProfile(
                    exerciseId,
                    name,
                    MeasuredMetric.DISTANCE_METERS,
                    meters,
                    performedAt,
                    tier,
                )
        }
        val duration = sets.mapNotNull { it.durationSeconds?.takeIf { seconds -> seconds > 0 } }.sum()
        if (duration > 0) {
            val seconds = duration.toDouble()
            out +=
                ActivityPerformanceProfile(
                    exerciseId,
                    name,
                    MeasuredMetric.DURATION_SECONDS,
                    seconds,
                    performedAt,
                    tier,
                )
        }
        if (meters > 0.0 && duration > 0) {
            val pace = meters / duration
            out +=
                ActivityPerformanceProfile(
                    exerciseId,
                    name,
                    MeasuredMetric.PACE_METERS_PER_SECOND,
                    pace,
                    performedAt,
                    tier,
                )
        }
        if (sets.size > 1 && reps > 0) {
            val count = sets.size.toDouble()
            out += ActivityPerformanceProfile(exerciseId, name, MeasuredMetric.SET_COUNT, count, performedAt, tier)
        }
        return out
    }

    private fun addVolume(
        out: MutableList<ActivityPerformanceProfile>,
        sample: VolumeSample,
    ) {
        val volume =
            sample.sets.sumOf { set ->
                val setReps = set.reps ?: 0
                val weight = set.weight ?: 0.0
                if (setReps > 0 && weight > 0.0) weight * setReps else 0.0
            }
        if (volume > 0.0) {
            out +=
                ActivityPerformanceProfile(
                    sample.exerciseId,
                    sample.name,
                    MeasuredMetric.VOLUME,
                    volume,
                    sample.performedAt,
                    sample.tier,
                )
        }
    }

    private data class VolumeSample(
        val exerciseId: String,
        val name: String,
        val sets: List<WorkoutSet>,
        val performedAt: Long,
        val tier: PerformanceDataTier,
    )
}
