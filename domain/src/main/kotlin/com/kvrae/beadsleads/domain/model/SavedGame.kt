package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Match

/** An unfinished game, with the score of the games before it */
data class SavedGame(
    val match: Match,
    val series: Series,
    /** The number of moves from which a hint is available again: kept, so leaving the game doesn't bring one back */
    val hintReadyAt: Int = 0,
    /** The same for taking a move back */
    val undoReadyAt: Int = 0,
)
