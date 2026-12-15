package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.repository.StatsRepository

/** Adds a finished game against the CPU to the stats. Any other match is ignored. */
class RecordResult(private val stats: StatsRepository) {
    suspend operator fun invoke(match: Match) {
        if (!match.isOver || match.mode != Mode.VsCpu) return
        stats.update { it.plus(match.level, won = match.winner?.let { winner -> winner == Player.One }) }
    }
}
