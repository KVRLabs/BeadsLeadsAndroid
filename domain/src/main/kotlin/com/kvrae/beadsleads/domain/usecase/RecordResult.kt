package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.repository.StatsRepository

/** Adds a finished game against the CPU to the stats, and the match if the game decided it. Any other game is ignored. */
class RecordResult(private val stats: StatsRepository) {
    suspend operator fun invoke(match: Match, series: Series = Series()) {
        if (!match.isOver || match.mode != Mode.VsCpu) return
        stats.update { stats ->
            if (match.isArcade) return@update if (match.winner == Player.One) stats.copy(arcadeWins = stats.arcadeWins + 1) else stats
            val next = stats.plus(match.level, won = match.winner?.let { it == Player.One })
            if (series.winner == Player.One) next.copy(matchesWon = next.matchesWon + 1) else next
        }
    }
}
