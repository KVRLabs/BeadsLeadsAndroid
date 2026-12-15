package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Cpu
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Solver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The CPU's thinking, kept off the main thread */
class CpuPlayer(private val background: CoroutineDispatcher = Dispatchers.Default) {
    /** Solves the game ahead of the first move */
    suspend fun warmUp() = withContext(background) { Solver.warmUp() }

    /** The CPU's own move, as good as the match's level */
    suspend fun move(match: Match): Move = withContext(background) { Cpu.move(match, Player.Two) }

    /** The best move for [player], at any level */
    suspend fun hint(match: Match, player: Player): Move = withContext(background) { Cpu.best(match, player) }
}
