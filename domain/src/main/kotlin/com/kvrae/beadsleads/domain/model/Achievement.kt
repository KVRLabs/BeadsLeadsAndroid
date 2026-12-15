package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Level

/** A goal, and the look it unlocks. Saved by name: don't rename them. */
enum class Achievement(val goal: Int, val reward: Look, private val count: (Stats, PuzzleProgress) -> Int) {
    FirstWin(1, BoardStyle.Rose, { stats, _ -> stats.won }),
    FirstPuzzle(1, BeadColors.Frost, { _, puzzles -> puzzles.solved }),
    TenWins(10, BoardStyle.Mint, { stats, _ -> stats.won }),
    WinStreak(5, BeadColors.Ember, { stats, _ -> stats.bestStreak }),
    MatchWon(1, BeadColors.Jungle, { stats, _ -> stats.matchesWon }),
    BeatHard(1, Background.Volcano, { stats, _ -> stats.wins[Level.Hard] ?: 0 }),
    PuzzleWeek(7, Background.Aurora, { _, puzzles -> puzzles.bestStreak }),
    PerfectTen(10, BeadColors.Gold, { _, puzzles -> puzzles.perfect }),
    FiftyWins(50, BoardStyle.Lilac, { stats, _ -> stats.won });

    /** How far along, up to [goal] */
    fun progress(stats: Stats, puzzles: PuzzleProgress) = count(stats, puzzles).coerceAtMost(goal)
}

/** What has to be achieved for this look; null for those that are free */
val Look.achievement get() = Achievement.entries.find { it.reward == this }
