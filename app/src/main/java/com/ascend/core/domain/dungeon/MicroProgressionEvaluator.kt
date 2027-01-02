package com.ascend.core.domain.dungeon

/** PROPOSED micro-progression bands. Noise margins keep measurement jitter from counting. */
object MicroProgressionEvaluator {
    fun noiseMargin(
        experience: ActivityExperience,
        metric: MeasuredMetric,
    ): Double {
        val base =
            when (experience) {
                ActivityExperience.BEGINNER -> AdaptiveWeaknessBalance.NOISE_BEGINNER
                ActivityExperience.INTERMEDIATE -> AdaptiveWeaknessBalance.NOISE_INTERMEDIATE
                ActivityExperience.VETERAN -> AdaptiveWeaknessBalance.NOISE_VETERAN
            }
        val distanceNoise =
            metric == MeasuredMetric.DISTANCE_METERS || metric == MeasuredMetric.PACE_METERS_PER_SECOND
        return if (distanceNoise) base + AdaptiveWeaknessBalance.NOISE_DISTANCE_EXTRA else base
    }

    fun preferredPrMetric(metric: MeasuredMetric): Boolean =
        metric == MeasuredMetric.REPS ||
            metric == MeasuredMetric.VOLUME ||
            metric == MeasuredMetric.DISTANCE_METERS ||
            metric == MeasuredMetric.DURATION_SECONDS

    fun verifiedPersonalRecord(
        current: Double,
        lifetimePr: Double?,
        experience: ActivityExperience,
        metric: MeasuredMetric,
    ): Boolean {
        val best = lifetimePr ?: return false
        val usable = preferredPrMetric(metric) && best > 0.0 && current > 0.0
        return usable && current > best * (1.0 + noiseMargin(experience, metric))
    }

    fun cooldownActive(
        lastBonusAt: Long?,
        performedAt: Long,
    ): Boolean =
        lastBonusAt != null &&
            lastBonusAt <= performedAt &&
            performedAt - lastBonusAt < AdaptiveWeaknessBalance.PR_COOLDOWN_MS

    fun band(
        previous: Double,
        current: Double,
        lifetimePr: Double?,
        experience: ActivityExperience,
        metric: MeasuredMetric,
    ): MicroProgressionBand {
        val noise = noiseMargin(experience, metric)
        val change = if (previous > 0.0 && current > 0.0) (current - previous) / previous else 0.0
        val verifiedPr = verifiedPersonalRecord(current, lifetimePr, experience, metric)
        return when {
            previous <= 0.0 || current <= 0.0 -> MicroProgressionBand.MAINTAIN
            verifiedPr -> MicroProgressionBand.VERIFIED_PR
            change <= noise -> MicroProgressionBand.MAINTAIN
            change < AdaptiveWeaknessBalance.SMALL_BELOW -> MicroProgressionBand.SMALL
            change < AdaptiveWeaknessBalance.MEANINGFUL_BELOW -> MicroProgressionBand.MEANINGFUL
            else -> MicroProgressionBand.SIGNIFICANT
        }
    }

    fun bonusPercent(band: MicroProgressionBand): Int =
        when (band) {
            MicroProgressionBand.MAINTAIN -> AdaptiveWeaknessBalance.BONUS_MAINTAIN
            MicroProgressionBand.SMALL -> AdaptiveWeaknessBalance.BONUS_SMALL
            MicroProgressionBand.MEANINGFUL -> AdaptiveWeaknessBalance.BONUS_MEANINGFUL
            MicroProgressionBand.SIGNIFICANT -> AdaptiveWeaknessBalance.BONUS_SIGNIFICANT
            MicroProgressionBand.VERIFIED_PR -> AdaptiveWeaknessBalance.BONUS_VERIFIED_PR
        }
}
