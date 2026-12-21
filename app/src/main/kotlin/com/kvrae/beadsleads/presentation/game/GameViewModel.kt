package com.kvrae.beadsleads.presentation.game

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.ads.AdBreaks
import com.kvrae.beadsleads.domain.rating.AskForRating
import com.kvrae.beadsleads.domain.ads.AdPacing
import com.kvrae.beadsleads.domain.ads.Ads
import com.kvrae.beadsleads.domain.game.Arcade
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Result
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.RecordResult
import com.kvrae.beadsleads.domain.usecase.ReviewGame
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.cue
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The match on screen: turns, the move timer and the CPU's pace */
class GameViewModel(
    private val settings: SettingsRepository,
    stats: StatsRepository,
    private val games: GameRepository,
    private val cpu: CpuPlayer,
    private val recordResult: RecordResult,
    private val reviewGame: ReviewGame,
    private val unlock: UnlockAchievements,
    private val ads: Ads,
    private val adBreaks: AdBreaks,
    private val askForRating: AskForRating,
) : MviViewModel<GameState, GameIntent, GameEffect>(GameState()) {
    /** Milliseconds left for this move, null without a timer. Apart from [state], as it changes ten times a second. */
    private val _clock = MutableStateFlow<Int?>(null)
    val clock = _clock.asStateFlow()

    /** What happens next without the player: the CPU's move, the timer running out, the result card */
    private var next: Job? = null

    /** As last read, to know at once whether an ad comes before the next game */
    private var pacing = AdPacing()

    init {
        viewModelScope.launch { settings.settings.collect { reduce { copy(settings = it) } } }
        viewModelScope.launch { stats.stats.collect { reduce { copy(stats = it) } } }
        viewModelScope.launch { cpu.warmUp() }
        viewModelScope.launch { ads.canReward.collect { reduce { copy(adsReady = it) } } }
        viewModelScope.launch { adBreaks.pacing.collect { pacing = it } }
    }

    override fun send(intent: GameIntent) {
        when (intent) {
            is GameIntent.Start -> {
                reduce { copy(series = Series(target = intent.firstTo), hintReadyAt = 0, undoReadyAt = 0) }
                begin(newMatch(intent.mode, intent.level, last = null, intent.arcade))
            }
            is GameIntent.Continue -> {
                reduce { copy(series = intent.game.series, hintReadyAt = intent.game.hintReadyAt, undoReadyAt = intent.game.undoReadyAt) }
                begin(intent.game.match)
            }
            // The buttons still take taps while the screen changes: one must not start a game behind the menu
            GameIntent.Restart -> if (now.active && !now.onBreak) {
                if (now.asksLevel) reduce { copy(choosingLevel = true) } else restart(now.match.level)
            }
            is GameIntent.RestartAt -> if (now.active && now.choosingLevel && !now.onBreak) restart(intent.level)
            is GameIntent.Play -> if (now.canPlay && now.match.canPlay(intent.move)) commit(intent.move)
            GameIntent.Undo -> undo()
            GameIntent.ShowHint -> showHint()
            is GameIntent.OfferAd -> if (now.mayOffer(intent.offer)) {
                reduce { copy(adOffer = intent.offer, adMissed = false) }
                proceed()
            }
            GameIntent.WatchAd -> watchAd()
            GameIntent.CloseAdOffer -> if (now.adOffer != null && !now.watching) {
                reduce { copy(adOffer = null, adMissed = false) }
                proceed()
            }
            GameIntent.ToggleSound -> viewModelScope.launch { settings.update { it.copy(sound = !it.sound) } }
            GameIntent.Pause -> setPaused(true)
            GameIntent.Resume -> setPaused(false)
            GameIntent.OpenReview -> openReview()
            is GameIntent.StepReview -> reduce {
                copy(review = review?.run { copy(at = (at + intent.by).coerceIn(0, review.moves.size)) })
            }
            GameIntent.CloseReview -> reduce { copy(review = null) }
            GameIntent.Back -> when {
                now.adOffer != null -> send(GameIntent.CloseAdOffer)
                now.choosingLevel -> reduce { copy(choosingLevel = false) }
                now.review != null -> reduce { copy(review = null) }
                now.match.isOver -> leave()
                else -> setPaused(!now.paused)
            }
            GameIntent.Leave -> leave()
        }
    }

    /** As set in Settings. Taking turns, the player starts the first game, then whoever didn't start the [last] one. */
    private fun firstPlayer(mode: Mode, last: Player?): Player? = when {
        mode == Mode.VsPlayer -> null
        now.settings.starter == Starter.Cpu -> Player.Two
        now.settings.starter == Starter.Turns -> last?.other ?: Player.One
        else -> Player.One
    }

    private fun nextMatch(level: Level = now.match.level) = now.match.let { newMatch(it.mode, level, it.first, it.isArcade) }

    private fun newMatch(mode: Mode, level: Level, last: Player?, arcade: Boolean) =
        Match(mode, level, first = firstPlayer(mode, last), fairStart = now.settings.fairStart, arcade = if (arcade) Arcade() else null)

    /** After a finished game, an ad first when one is due: rarely, see [AdPacing.isDue] */
    private fun restart(level: Level) {
        if (!now.match.isOver || !adBreaks.isDue(pacing, now.stats.played)) return startAgain(level)
        reduce { copy(onBreak = true) }
        viewModelScope.launch {
            adBreaks.play()
            reduce { copy(onBreak = false) }
            startAgain(level)
        }
    }

    private fun startAgain(level: Level) {
        val match = nextMatch(level)
        // Not just the game: one about to be lost would never count
        val newMatch = now.series.target > 0 && (now.series.winner != null || !now.match.isOver)
        val fromZero = newMatch || level != now.match.level
        reduce { copy(hintReadyAt = 0, undoReadyAt = 0, series = if (fromZero) Series(target = series.target) else series) }
        begin(match)
    }

    private fun begin(match: Match) {
        reduce { copy(match = match, active = true, paused = false, choosingLevel = false, resultShown = false, hint = null, timeUp = false, review = null, unlocked = emptyList(), adOffer = null, adMissed = false) }
        save()
        resetClock()
        proceed()
    }

    private fun leave() {
        if (!now.active) return
        next?.cancel()
        reduce { copy(active = false) }
        emit(GameEffect.Exit)
    }

    private fun setPaused(paused: Boolean) {
        if (!now.active || now.match.isOver || now.paused == paused) return
        reduce { copy(paused = paused) }
        proceed()
    }

    private fun showHint() {
        val match = now.match
        val turn = match.turn ?: return
        val every = now.settings.hintEvery
        if (!now.canPlay || every == 0 || now.hintWait > 0) return
        reduce { copy(hintReadyAt = match.moves + 2 * every) }
        save()
        viewModelScope.launch {
            val best = cpu.hint(match, turn)
            reduce { if (this.match == match) copy(hint = best) else this }
        }
    }

    /** Once in a few turns: it gives the full time again, so without a wait nobody would ever run out */
    private fun undo() {
        if (!now.canUndo) return
        val match = now.match.undo() ?: return
        reduce { copy(match = match, hint = null, timeUp = false, undoReadyAt = match.moves + 2 * UNDO_EVERY) }
        save()
        resetClock()
        proceed()
    }

    /** The ad asked for; once watched to the end, the wait is over and the undo or hint comes at once */
    private fun watchAd() {
        val offer = now.adOffer ?: return
        if (now.watching) return
        reduce { copy(watching = true) }
        viewModelScope.launch {
            val earned = ads.reward()
            // A real ad is a screen of its own: leaving the game for it paused it
            reduce { copy(watching = false, paused = false, adMissed = !earned, adOffer = offer.takeUnless { earned }) }
            if (earned) when (offer) {
                AdOffer.Undo -> {
                    reduce { copy(undoReadyAt = 0) }
                    undo()
                }
                AdOffer.Hint -> {
                    reduce { copy(hintReadyAt = 0) }
                    showHint()
                }
            }
            proceed()
        }
    }

    private fun openReview() {
        val match = now.match
        // Only the normal game is solved, so only there a move can be judged
        if (!now.active || !match.isOver || match.isArcade) return
        viewModelScope.launch {
            val review = reviewGame(match)
            reduce { if (active && this.match == match) copy(review = ReviewState(review)) else this }
        }
    }

    /** Keeps the game to continue later, until it is over. Between two games of a match, that is the next one. */
    private fun save() {
        val game = if (now.match.isOver) SavedGame(nextMatch(), now.series) else SavedGame(now.match, now.series, now.hintReadyAt, now.undoReadyAt)
        viewModelScope.launch { games.save(game.takeIf { it.isWorthKeeping }) }
    }

    private fun commit(move: Move, timeUp: Boolean = false) {
        val match = now.match.play(move)
        reduce { copy(match = match, hint = null, timeUp = timeUp, series = series.plus(match.winner)) }
        if (timeUp) emit(GameEffect.Feedback(Cue.TimeUp))
        emit(GameEffect.Feedback(move.cue))
        save()
        if (match.isOver) {
            val series = now.series
            viewModelScope.launch {
                adBreaks.gameFinished()
                recordResult(match, series)
                val new = unlock()
                reduce { if (this.match == match) copy(unlocked = new) else this }
                askForRating(match)
            }
        }
        resetClock()
        proceed()
    }

    private fun resetClock() {
        _clock.value = now.settings.timer.takeIf { it > 0 }?.times(1000)
    }

    private fun proceed() {
        next?.cancel()
        // An ad offered stops the time like a pause, without the pause menu
        if (now.paused || now.adOffer != null) return
        val match = now.match
        next = viewModelScope.launch {
            // Nobody's time runs while a power is shown
            if (match.last?.power != null) delay(POWER_TIME.toLong())
            when {
                match.isOver -> {
                    delay(400)
                    emit(GameEffect.Feedback(Cue.GameOver))
                    delay(if (match.result == Result.Draw) 300 else 1100)
                    reduce { copy(resultShown = true) }
                }
                match.isCpuTurn -> {
                    // Its counter runs too, though it never thinks long enough to run out
                    val counter = launch { countDown() }
                    delay(THINK.getValue(match.level) + (0L..300L).random())
                    val move = cpu.move(match)
                    counter.cancel()
                    commit(move)
                }
                else -> {
                    countDown()
                    // Out of time, not just without a timer
                    if (_clock.value != null) commit(match.randomMove(), timeUp = true)
                }
            }
        }
    }

    /** Returns at zero, or at once without a timer */
    private suspend fun countDown() {
        while (true) {
            val left = _clock.value ?: return
            if (left <= 0) return
            delay(TICK.toLong())
            _clock.value = left - TICK
            when (left - TICK) {
                4000, 5000 -> emit(GameEffect.Feedback(Cue.Tick))
                1000, 2000, 3000 -> emit(GameEffect.Feedback(Cue.TickLast))
            }
        }
    }

    private companion object {
        const val TICK = 100

        /** The turns from one undo to the next */
        const val UNDO_EVERY = 3
        val THINK = mapOf(Level.Easy to 450L, Level.Normal to 650L, Level.Hard to 850L)
    }
}
