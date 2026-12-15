package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player

enum class Verdict {
    /** As good as any other move */
    Good,

    /** Still winning, but another move wins sooner */
    Slow,

    /** Had a win and let it go */
    MissedWin,

    /** Gives the opponent a win they didn't have */
    Blunder;

    val isMistake get() = this == MissedWin || this == Blunder
}

/** One move of a finished game, judged. [better] is set unless the move was [Verdict.Good]. */
data class ReviewedMove(val player: Player, val after: Match, val verdict: Verdict, val better: Move?)

data class Review(val start: Match, val moves: List<ReviewedMove>) {
    fun mistakesOf(player: Player) = moves.count { it.player == player && it.verdict.isMistake }
}
