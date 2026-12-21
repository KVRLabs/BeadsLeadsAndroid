package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Level

/** Games against the CPU. Two-player games aren't counted: both players share the phone. */
data class Stats(
    val played: Int = 0,
    val wins: Map<Level, Int> = emptyMap(),
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Matches of several games */
    val matchesWon: Int = 0,
    /** Arcade games won. They count here only: with powers they are another game. */
    val arcadeWins: Int = 0,
) {
    val won get() = wins.values.sum()

    /** [won] is null for a draw, which keeps the streak */
    fun plus(level: Level, won: Boolean?): Stats {
        val streak = when (won) {
            true -> streak + 1
            false -> 0
            null -> streak
        }
        return copy(
            played = played + 1,
            wins = if (won == true) wins + (level to (wins[level] ?: 0) + 1) else wins,
            streak = streak,
            bestStreak = maxOf(bestStreak, streak),
        )
    }
}
