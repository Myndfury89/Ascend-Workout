package com.ascend.feature.workouts

/** Outcome of reading the optional per-set time field on a distance set. */
sealed interface TimeInput {
    /**
     * The field is blank, whitespace, or resolves to zero seconds. This is a valid
     * state: the set is logged distance-only and no time is stored (`durationSeconds = null`).
     */
    data object None : TimeInput

    /** A positive duration in whole seconds to store alongside the distance. */
    data class Seconds(val value: Long) : TimeInput

    /**
     * The field is non-blank but not a valid `mm:ss` time. The Add button stays
     * disabled while the field is in this state.
     */
    data object Invalid : TimeInput
}

/**
 * Parses the optional "Time (mm:ss)" field for distance sets (K10 / Pathways PR 9).
 *
 * Accepts `m:ss` or `mm:ss` (e.g. `1:30`, `0:45`, `12:00`). Blank, whitespace, a bare
 * `0`, or any value resolving to zero seconds yields [TimeInput.None] so the set logs
 * distance-only without writing a zero duration. Everything else that is not a clean
 * `mm:ss` — bare integers like `90`, decimals, negatives, `1:60`, letters — is
 * [TimeInput.Invalid] so the UI can block the add. Seconds are always two digits in
 * `00..59`; minutes are one or two digits.
 */
object TimeInputParser {
    private const val SECONDS_PER_MINUTE = 60L
    private val PATTERN = Regex("""^(\d{1,2}):(\d{2})$""")

    fun parse(raw: String): TimeInput {
        val trimmed = raw.trim()
        val match = PATTERN.matchEntire(trimmed)
        return when {
            trimmed.isEmpty() || trimmed == "0" || trimmed == "00" -> TimeInput.None
            match == null -> TimeInput.Invalid
            else -> {
                val minutes = match.groupValues[1].toLong()
                val seconds = match.groupValues[2].toLong()
                when {
                    seconds >= SECONDS_PER_MINUTE -> TimeInput.Invalid
                    minutes == 0L && seconds == 0L -> TimeInput.None
                    else -> TimeInput.Seconds(minutes * SECONDS_PER_MINUTE + seconds)
                }
            }
        }
    }

    /** Formats a stored duration back to `m:ss` for display on a logged set. */
    fun format(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val minutes = safe / SECONDS_PER_MINUTE
        val remainder = safe % SECONDS_PER_MINUTE
        return "%d:%02d".format(minutes, remainder)
    }
}
