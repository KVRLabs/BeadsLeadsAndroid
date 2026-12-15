package com.kvrae.beadsleads.presentation.tutorial

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Lesson
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.presentation.feedback.Cue

data class TutorialState(
    val lesson: Lesson = Lesson.Place,
    val match: Match = lesson.start,
    val solved: Boolean = false,
    /** The last try was a legal move, but not the one asked for */
    val missed: Boolean = false,
    /** The finger shows the move. From the start in the first lesson, later after a miss or on request. */
    val showing: Boolean = true,
    /** All lessons are done: the tips and what to do next */
    val finished: Boolean = false,
    val settings: Settings = Settings(),
)

sealed interface TutorialIntent {
    /** From the first lesson */
    data object Start : TutorialIntent
    data class Play(val move: Move) : TutorialIntent
    data object ShowMe : TutorialIntent
    data object Next : TutorialIntent
    data object Leave : TutorialIntent

    /** Leaves to choose a game */
    data object PlayGame : TutorialIntent
}

sealed interface TutorialEffect {
    data class Feedback(val cue: Cue) : TutorialEffect
    data class Exit(val toGame: Boolean) : TutorialEffect
}
