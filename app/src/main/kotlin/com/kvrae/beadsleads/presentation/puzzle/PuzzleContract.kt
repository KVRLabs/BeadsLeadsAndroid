package com.kvrae.beadsleads.presentation.puzzle

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Puzzle
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.presentation.feedback.Cue

data class PuzzleState(
    /** The day the puzzle is for, counted from 1970 */
    val day: Long = 0,
    /** Null until it has been found */
    val puzzle: Puzzle? = null,
    val match: Match? = null,
    /** The moves still needed, the one to play now included */
    val left: Int = 0,
    /** The last try was a legal move, but not a right one */
    val missed: Boolean = false,
    /** The right move, after asking for it */
    val shown: Move? = null,
    /** No wrong move and no help so far */
    val perfect: Boolean = true,
    /** The card at the end */
    val solved: Boolean = false,
    /** Achievements this puzzle has just brought */
    val unlocked: List<Achievement> = emptyList(),
    val progress: PuzzleProgress = PuzzleProgress(),
    val settings: Settings = Settings(),
)

sealed interface PuzzleIntent {
    /** Today's puzzle, from the start */
    data object Start : PuzzleIntent
    data class Play(val move: Move) : PuzzleIntent
    data object ShowMe : PuzzleIntent
    data object Leave : PuzzleIntent
}

sealed interface PuzzleEffect {
    data class Feedback(val cue: Cue) : PuzzleEffect
    data object Exit : PuzzleEffect
}
