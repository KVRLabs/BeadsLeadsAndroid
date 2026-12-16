package com.kvrae.beadsleads.presentation.game

import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.Review
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.presentation.feedback.Cue

data class GameState(
    val match: Match = Match(Mode.VsCpu),
    /** False before the first game and after leaving one. The board stays drawn while the screen changes. */
    val active: Boolean = false,
    val series: Series = Series(),
    val paused: Boolean = false,
    /** The choice of a level for the next game, over the pause menu or the result card */
    val choosingLevel: Boolean = false,
    /** The result card, shown once the winning line has been drawn */
    val resultShown: Boolean = false,
    /** The best move, after the Hint button */
    val hint: Move? = null,
    /** The number of moves in the game from which a hint is available again */
    val hintReadyAt: Int = 0,
    /** The same for taking a move back */
    val undoReadyAt: Int = 0,
    /** The last move was played by the timer */
    val timeUp: Boolean = false,
    val settings: Settings = Settings(),
    val stats: Stats = Stats(),
    /** Open after a game, from its result card */
    val review: ReviewState? = null,
    /** Achievements this game has just brought */
    val unlocked: List<Achievement> = emptyList(),
) {
    /** A person can move now */
    val canPlay get() = active && !paused && !match.isOver && !match.isCpuTurn

    /**
     * The player's turns until the next hint, 0 when there is one. Counted from the moves on the board, so taking
     * moves back and playing them again doesn't bring it closer.
     */
    val hintWait get() = turnsUntil(hintReadyAt)

    /** The same for undo */
    val undoWait get() = turnsUntil(undoReadyAt)

    private fun turnsUntil(moves: Int) = ((moves - match.moves + 1) / 2).coerceAtLeast(0)

    /** Restarting asks for a level: not against a person, nor between two games of a match */
    val asksLevel get() = match.mode == Mode.VsCpu && !(match.isOver && series.target > 0 && series.winner == null)

    val canUndo get() = settings.undo && undoWait == 0 && active && !paused && match.undo() != null
}

/** A finished game, shown after its first [at] moves */
data class ReviewState(val review: Review, val at: Int = 0) {
    /** The move that led to the position shown, null on the empty board */
    val move get() = review.moves.getOrNull(at - 1)
    val match get() = move?.after ?: review.start
}

sealed interface GameIntent {
    /** A first game, with the score back at zero. With [firstTo], a match to that many wins. */
    data class Start(val mode: Mode, val level: Level = Level.Normal, val firstTo: Int = 0, val arcade: Boolean = false) : GameIntent

    /** Picks up the game that was left unfinished */
    data class Continue(val game: SavedGame) : GameIntent

    /**
     * Another game like this one, keeping the score. Starts the match again when it is over or the game isn't.
     * Against the CPU it asks for the level first, see [GameState.asksLevel].
     */
    data object Restart : GameIntent

    /** The level chosen for that game. Another one than before puts the score back at zero: wins on two levels don't add up. */
    data class RestartAt(val level: Level) : GameIntent

    /** A person's move. Illegal moves are ignored. */
    data class Play(val move: Move) : GameIntent
    data object Undo : GameIntent
    data object ShowHint : GameIntent
    data object ToggleSound : GameIntent
    data object Pause : GameIntent
    data object Resume : GameIntent

    data object OpenReview : GameIntent
    data class StepReview(val by: Int) : GameIntent
    data object CloseReview : GameIntent

    /** The system's Back: closes the level choice or the review, pauses or resumes, and leaves once the game is over */
    data object Back : GameIntent
    data object Leave : GameIntent
}

sealed interface GameEffect {
    data class Feedback(val cue: Cue) : GameEffect
    data object Exit : GameEffect
}
