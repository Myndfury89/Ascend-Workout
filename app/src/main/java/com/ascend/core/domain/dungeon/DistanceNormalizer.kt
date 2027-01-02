package com.ascend.core.domain.dungeon

/**
 * Internal distance math uses meters. Display units stay on the workout record.
 * 1 km = 1,000 m. 1 international mile = 1,609.344 m (NIST).
 */
object DistanceNormalizer {
    const val METERS_PER_KILOMETER = 1000.0
    const val METERS_PER_MILE = 1609.344

    fun toMeters(
        value: Double,
        unit: String,
    ): Double? {
        if (!value.isFinite() || value <= 0.0) return null
        val key = unit.trim().lowercase().removePrefix("distance").trim()
        val meters =
            when (key) {
                "m", "meter", "meters", "metre", "metres" -> value
                "km", "kilometer", "kilometers", "kilometre", "kilometres" -> value * METERS_PER_KILOMETER
                "mi", "mile", "miles" -> value * METERS_PER_MILE
                else -> null
            }
        return meters?.takeIf { it.isFinite() && it > 0.0 }
    }

    fun fromMeters(
        meters: Double,
        unit: String,
    ): Double? {
        if (!meters.isFinite() || meters <= 0.0) return null
        val key = unit.trim().lowercase().removePrefix("distance").trim()
        return when (key) {
            "m", "meter", "meters", "metre", "metres" -> meters
            "km", "kilometer", "kilometers", "kilometre", "kilometres" -> meters / METERS_PER_KILOMETER
            "mi", "mile", "miles" -> meters / METERS_PER_MILE
            else -> null
        }
    }
}
