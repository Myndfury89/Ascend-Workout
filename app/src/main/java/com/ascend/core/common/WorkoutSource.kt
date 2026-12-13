package com.ascend.core.common

internal fun workoutSourceName(origin: String): String =
    when (origin) {
        "com.sec.android.app.shealth" -> "Samsung Health"
        "je.fit", "com.jefit.jefit" -> "JEFIT"
        "com.strava" -> "Strava"
        "com.fitbit.FitbitMobile" -> "Fitbit"
        else -> origin
    }

// Correct older imported labels at display time without rewriting workout IDs or awarding XP.
internal fun workoutTitle(
    id: String,
    title: String,
): String {
    if (!id.startsWith("hc-") || " · " !in title) return title
    val source = title.substringAfterLast(" · ")
    return title.removeSuffix(source) + workoutSourceName(source)
}
