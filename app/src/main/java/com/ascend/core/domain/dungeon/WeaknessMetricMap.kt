package com.ascend.core.domain.dungeon

internal object WeaknessMetricMap {
    fun categoryFor(metric: MeasuredMetric): WeaknessCategory? =
        when (metric) {
            MeasuredMetric.LOAD, MeasuredMetric.REPS, MeasuredMetric.VOLUME -> WeaknessCategory.POWER
            MeasuredMetric.DISTANCE_METERS, MeasuredMetric.DURATION_SECONDS -> WeaknessCategory.ENDURANCE
            MeasuredMetric.PACE_METERS_PER_SECOND -> WeaknessCategory.VELOCITY
            MeasuredMetric.SET_COUNT -> WeaknessCategory.PRECISION
        }

    fun unitLabel(metric: MeasuredMetric): String =
        when (metric) {
            MeasuredMetric.REPS -> "reps"
            MeasuredMetric.LOAD -> "kg"
            MeasuredMetric.VOLUME -> "volume"
            MeasuredMetric.DISTANCE_METERS -> "m"
            MeasuredMetric.DURATION_SECONDS -> "seconds"
            MeasuredMetric.PACE_METERS_PER_SECOND -> "m/s"
            MeasuredMetric.SET_COUNT -> "sets"
        }
}
