package com.kvrae.beadsleads.presentation.puzzle

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.isFastest
import com.kvrae.beadsleads.domain.game.movesToWin
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The puzzle of the day, or one of the collection. A wrong move goes back, so it can't be lost: only solved, with or without mistakes. */
class PuzzleViewModel(
    settings: SettingsRepository,
    private val puzzles: PuzzleRepository,
    private val find: FindPuzzle,
    private val cpu: CpuPlayer,
    private val unlock: UnlockAchievements,
    private val today: () -> Long,
) : MviViewModel<PuzzleState, PuzzleIntent, PuzzleEffect>(PuzzleState()) {
    /** Finding the puzzle, then the CPU's answer or the card at the end */
    private var next: Job? = null

    init {
        viewModelScope.launch { settings.settings.collect { reduce { copy(settings = it) } } }
        viewModelScope.launch { puzzles.progress.collect { reduce { copy(progress = it) } } }
    }

    override fun send(intent: PuzzleIntent) {
        when (intent) {
            is PuzzleIntent.Start -> start(intent.number)
            is PuzzleIntent.Play -> play(intent.move)
            PuzzleIntent.ShowMe -> showMe()
            PuzzleIntent.Leave -> {
                next?.cancel()
                emit(PuzzleEffect.Exit)
            }
        }
    }

    private fun start(number: Int?) {
        next?.cancel()
        val day = today()
        reduce { PuzzleState(number, day = day, settings = settings, progress = progress) }
        next = viewModelScope.launch {
            val collection = find.collection()
            val puzzle = if (number == null) find.daily(day) else collection[number]
            reduce { copy(hasNext = number != null && number < collection.lastIndex, puzzle = puzzle, match = puzzle.start, left = puzzle.moves) }
        }
    }

    private fun play(move: Move) {
        val match = now.match ?: return
        if (match.turn != Player.One || !match.canPlay(move)) return
        if (!match.isFastest(move)) {
            // The match stays as it was, so the bead goes back
            reduce { copy(missed = true, perfect = false) }
            emit(PuzzleEffect.Feedback(Cue.Fail))
            return
        }
        val after = match.play(move)
        reduce { copy(match = after, left = left - 1, missed = false, shown = null) }
        emit(PuzzleEffect.Feedback(Cue.Drop))
        if (after.isOver) solved()
        next = viewModelScope.launch {
            if (after.isOver) {
                delay(400)
                emit(PuzzleEffect.Feedback(Cue.GameOver))
                delay(1100)
                reduce { copy(solved = true) }
            } else {
                delay(700)
                val answer = after.play(cpu.move(after))
                reduce { copy(match = answer, left = answer.movesToWin()) }
                emit(PuzzleEffect.Feedback(Cue.Drop))
            }
        }
    }

    /** Kept at once, also when the player leaves before the card shows */
    private fun solved() {
        val (number, day, perfect) = Triple(now.number, now.day, now.perfect)
        viewModelScope.launch {
            if (number != null) puzzles.solve(number, perfect)
            else {
                puzzles.update { it.plus(day, perfect) }
                val new = unlock()
                reduce { copy(unlocked = new) }
            }
        }
    }

    private fun showMe() {
        val match = now.match ?: return
        if (match.turn != Player.One) return
        val move = match.beads.movesOf(Player.One).first(match::isFastest)
        reduce { copy(shown = move, missed = false, perfect = false) }
    }
}
