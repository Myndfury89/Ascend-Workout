package com.ascend.core.domain.classes

import java.time.LocalDate

internal data class TrainingDay(val date: LocalDate, val path: String)

internal object TrainingPaths {
    private const val WINDOW = 28L

    // One vote per training day. Retain the current class on ties.
    fun assign(
        sessions: List<TrainingDay>,
        today: LocalDate,
        current: String?,
        useHistory: Boolean,
    ): String? {
        val past = sessions.filter { it.date < today }
        val eligible = if (useHistory && current == null) sessions.filter { it.date <= today } else past
        val last = eligible.maxOfOrNull { it.date } ?: return current
        val days = eligible.filter { it.date > last.minusDays(WINDOW) }.groupBy { it.date }
        return winner(days.values.map { day -> winner(day.map { it.path }, current) }, current) ?: current
    }

    fun winner(
        votes: List<String?>,
        current: String?,
    ): String? {
        val counts = votes.filterNotNull().groupingBy { it }.eachCount()
        val top = counts.values.maxOrNull() ?: return null
        val best = counts.filterValues { it == top }.keys
        return current?.takeIf { it in best } ?: best.minOrNull()
    }
}
