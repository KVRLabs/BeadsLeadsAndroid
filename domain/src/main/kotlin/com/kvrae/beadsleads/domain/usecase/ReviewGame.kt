package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Solver
import com.kvrae.beadsleads.domain.game.ownerOf
import com.kvrae.beadsleads.domain.model.Review
import com.kvrae.beadsleads.domain.model.ReviewedMove
import com.kvrae.beadsleads.domain.model.Verdict
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Judges every move of a game against the solved one */
class ReviewGame(private val background: CoroutineDispatcher = Dispatchers.Default) {
    suspend operator fun invoke(match: Match): Review = withContext(background) {
        val start = Match(match.mode, match.level, first = match.first, fairStart = match.fairStart)
        var before = start
        Review(start, match.history.map { move -> judge(before, move).also { before = it.after } })
    }

    private fun judge(before: Match, move: Move): ReviewedMove {
        val player = ownerOf(move.bead)
        // From the opponent's side, who moves next: below 0 they lose, above 0 they win
        fun reply(move: Move) = Solver.value(before.beads.after(move), player.other)
        // Best first: the fastest win, then a draw, then the slowest loss
        fun rank(reply: Int) = when {
            reply < 0 -> 1000 + reply
            reply > 0 -> -1000 + reply
            else -> 0
        }

        val played = reply(move)
        val better = before.beads.movesOf(player).filter(before::canPlay).maxBy { rank(reply(it)) }
        val best = reply(better)
        val verdict = when {
            played > 0 && best <= 0 -> Verdict.Blunder
            played == 0 && best < 0 -> Verdict.MissedWin
            played < 0 && rank(played) < rank(best) -> Verdict.Slow
            else -> Verdict.Good
        }
        return ReviewedMove(player, before.play(move), verdict, better.takeIf { verdict != Verdict.Good })
    }
}
