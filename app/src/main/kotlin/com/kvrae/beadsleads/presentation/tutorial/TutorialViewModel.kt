package com.kvrae.beadsleads.presentation.tutorial

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Lesson
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.cue
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.launch

/** How to play, learned by playing: one lesson after the other, with no way to lose */
class TutorialViewModel(settings: SettingsRepository) : MviViewModel<TutorialState, TutorialIntent, TutorialEffect>(TutorialState()) {
    init {
        viewModelScope.launch { settings.settings.collect { reduce { copy(settings = it) } } }
    }

    override fun send(intent: TutorialIntent) {
        when (intent) {
            TutorialIntent.Start -> reduce { TutorialState(settings = settings) }
            is TutorialIntent.Play -> play(intent.move)
            TutorialIntent.ShowMe -> reduce { copy(showing = true) }
            TutorialIntent.Next -> if (now.solved) next()
            TutorialIntent.Leave -> emit(TutorialEffect.Exit(toGame = false))
            TutorialIntent.PlayGame -> emit(TutorialEffect.Exit(toGame = true))
        }
    }

    private fun play(move: Move) {
        if (now.solved || !now.match.canPlay(move)) return
        if (now.lesson.isSolvedBy(move)) {
            reduce { copy(match = match.play(move), solved = true, missed = false, showing = false) }
            emit(TutorialEffect.Feedback(if (now.match.isOver) Cue.GameOver else move.cue))
        } else {
            // The match stays as it was, so the bead goes back
            reduce { copy(missed = true, showing = true) }
            emit(TutorialEffect.Feedback(Cue.Fail))
        }
    }

    private fun next() {
        val lesson = Lesson.entries.getOrNull(now.lesson.ordinal + 1)
        reduce {
            if (lesson == null) copy(finished = true)
            else TutorialState(lesson, showing = false, settings = settings)
        }
    }
}
