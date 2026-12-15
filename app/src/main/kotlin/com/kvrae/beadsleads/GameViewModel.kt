package com.kvrae.beadsleads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.data.GameStore
import com.kvrae.beadsleads.data.Settings
import com.kvrae.beadsleads.data.Stats
import com.kvrae.beadsleads.game.Cpu
import com.kvrae.beadsleads.game.Level
import com.kvrae.beadsleads.game.Match
import com.kvrae.beadsleads.game.Mode
import com.kvrae.beadsleads.game.Move
import com.kvrae.beadsleads.game.Player
import com.kvrae.beadsleads.game.Result
import com.kvrae.beadsleads.game.Solver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { Splash, Menu, Game }
enum class MenuPanel { Main, Modes, Level, Settings, Stats, HowTo }

/** Moments with a sound or a vibration */
enum class Cue { Click, Drop, Fail, Tick, GameOver }

/** Wins in a row of games in one mode */
data class Series(val one: Int = 0, val two: Int = 0) {
    operator fun get(player: Player) = if (player == Player.One) one else two
}

data class UiState(
    val screen: Screen = Screen.Splash,
    val panel: MenuPanel = MenuPanel.Main,
    val match: Match = Match(Mode.VsCpu),
    val series: Series = Series(),
    val paused: Boolean = false,
    /** The result card, shown once the winning line has been drawn */
    val resultShown: Boolean = false,
    /** The best move, after the Hint button */
    val hint: Move? = null,
    /** The last move was played by the timer */
    val timeUp: Boolean = false,
    val settings: Settings = Settings(),
    val stats: Stats = Stats(),
) {
    /** A person can move now */
    val canPlay get() = screen == Screen.Game && !paused && !match.isOver && !match.isCpuTurn
}

class GameViewModel(
    private val store: GameStore,
    private val background: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    /** Milliseconds left for this move, null without a timer. Apart from [state], as it changes ten times a second. */
    private val _clock = MutableStateFlow<Int?>(null)
    val clock = _clock.asStateFlow()

    private val _cues = Channel<Cue>(Channel.BUFFERED)
    val cues = _cues.receiveAsFlow()

    /** What happens next without the player: the CPU's move, the timer running out, the result card */
    private var next: Job? = null

    init {
        viewModelScope.launch {
            store.saved.collect { saved -> _state.update { it.copy(settings = saved.settings, stats = saved.stats) } }
        }
        viewModelScope.launch(background) { Solver.warmUp() }
    }

    fun cue(cue: Cue) {
        _cues.trySend(cue)
    }

    fun introDone() {
        if (_state.value.screen == Screen.Splash) _state.update { it.copy(screen = Screen.Menu) }
    }

    fun open(panel: MenuPanel) = _state.update { it.copy(panel = panel) }

    fun start(mode: Mode, level: Level = Level.Normal) {
        _state.update { it.copy(series = Series()) }
        begin(Match(mode, level))
    }

    fun restart() = begin(_state.value.match.let { Match(it.mode, it.level) })

    private fun begin(match: Match) {
        _state.update { it.copy(screen = Screen.Game, match = match, paused = false, resultShown = false, hint = null, timeUp = false) }
        resetClock()
        proceed()
    }

    fun leaveGame() {
        next?.cancel()
        _state.update { it.copy(screen = Screen.Menu, panel = MenuPanel.Main) }
    }

    fun setPaused(paused: Boolean) {
        val s = _state.value
        if (s.screen != Screen.Game || s.match.isOver || s.paused == paused) return
        _state.update { it.copy(paused = paused) }
        proceed()
    }

    /** A person's move. Illegal moves are ignored. */
    fun play(move: Move) {
        val s = _state.value
        if (s.canPlay && s.match.canPlay(move)) commit(move)
    }

    fun showHint() {
        val s = _state.value
        val turn = s.match.turn ?: return
        if (!s.canPlay) return
        viewModelScope.launch {
            val best = withContext(background) { Cpu.best(s.match, turn) }
            _state.update { if (it.match == s.match) it.copy(hint = best) else it }
        }
    }

    fun change(settings: Settings) {
        _state.update { it.copy(settings = settings) }
        viewModelScope.launch { store.update { it.copy(settings = settings) } }
    }

    fun resetStats() {
        viewModelScope.launch { store.update { it.copy(stats = Stats()) } }
    }

    private fun commit(move: Move, timeUp: Boolean = false) {
        val match = _state.value.match.play(move)
        val winner = (match.result as? Result.Win)?.winner
        _state.update {
            it.copy(
                match = match,
                hint = null,
                timeUp = timeUp,
                series = when (winner) {
                    Player.One -> it.series.copy(one = it.series.one + 1)
                    Player.Two -> it.series.copy(two = it.series.two + 1)
                    null -> it.series
                },
            )
        }
        cue(Cue.Drop)
        if (match.isOver && match.mode == Mode.VsCpu) {
            viewModelScope.launch { store.update { it.copy(stats = it.stats.plus(match.level, winner?.let { w -> w == Player.One })) } }
        }
        resetClock()
        proceed()
    }

    private fun resetClock() {
        _clock.value = _state.value.settings.timer.takeIf { it > 0 }?.times(1000)
    }

    private fun proceed() {
        next?.cancel()
        val s = _state.value
        if (s.paused) return
        next = viewModelScope.launch {
            when {
                s.match.isOver -> {
                    delay(400)
                    cue(Cue.GameOver)
                    delay(if (s.match.result == Result.Draw) 300 else 1100)
                    _state.update { it.copy(resultShown = true) }
                }
                s.match.isCpuTurn -> {
                    delay(THINK.getValue(s.match.level) + (0L..300L).random())
                    commit(withContext(background) { Cpu.move(s.match, Player.Two) })
                }
                else -> countDown(s.match)
            }
        }
    }

    /** At zero a random move is played, by a random player if nobody has started yet */
    private suspend fun countDown(match: Match) {
        while (true) {
            val left = _clock.value ?: return
            if (left <= 0) break
            delay(TICK.toLong())
            _clock.value = left - TICK
            if (left - TICK in listOf(1000, 2000, 3000)) cue(Cue.Tick)
        }
        commit(match.beads.movesOf(match.turn ?: Player.entries.random()).random(), timeUp = true)
    }

    private companion object {
        const val TICK = 100
        val THINK = mapOf(Level.Easy to 450L, Level.Normal to 650L, Level.Hard to 850L)
    }
}
