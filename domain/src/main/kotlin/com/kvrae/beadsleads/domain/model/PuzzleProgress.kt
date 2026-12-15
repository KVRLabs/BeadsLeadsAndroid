package com.kvrae.beadsleads.domain.model

/** The puzzles of the collection solved so far, by their number from 0. Every [perfect] one is in [solved] too. */
data class PuzzleCollection(val solved: Set<Int> = emptySet(), val perfect: Set<Int> = emptySet())

/** The daily puzzles solved so far. Days are counted from 1970. */
data class PuzzleProgress(
    val solved: Int = 0,
    /** Those solved without a wrong move or help */
    val perfect: Int = 0,
    val lastDay: Long? = null,
    private val streak: Int = 0,
    val bestStreak: Int = 0,
) {
    /** The puzzles solved day after day, as of [today]: a missed day ends it, today's still to come doesn't */
    fun streakOn(today: Long) = if (lastDay == today || lastDay == today - 1) streak else 0

    /** Only a day's first solution counts */
    fun plus(day: Long, perfect: Boolean): PuzzleProgress {
        if (lastDay == day) return this
        val streak = streakOn(day) + 1
        return PuzzleProgress(solved + 1, this.perfect + if (perfect) 1 else 0, day, streak, maxOf(bestStreak, streak))
    }
}
