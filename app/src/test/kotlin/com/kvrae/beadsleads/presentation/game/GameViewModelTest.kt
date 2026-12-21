package com.kvrae.beadsleads.presentation.game

import com.kvrae.beadsleads.domain.ads.AdBreaks
import com.kvrae.beadsleads.domain.ads.AdPacing
import com.kvrae.beadsleads.domain.game.Arcade
import com.kvrae.beadsleads.domain.game.Cpu
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.RecordResult
import com.kvrae.beadsleads.domain.usecase.ReviewGame
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.FakeAchievements
import com.kvrae.beadsleads.presentation.FakeAdPacing
import com.kvrae.beadsleads.presentation.FakeAds
import com.kvrae.beadsleads.presentation.FakeGames
import com.kvrae.beadsleads.presentation.FakePuzzles
import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.FakeStats
import com.kvrae.beadsleads.presentation.MainDispatcherRule
import com.kvrae.beadsleads.presentation.feedback.Cue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import com.kvrae.beadsleads.domain.rating.AskForRating
import com.kvrae.beadsleads.domain.rating.RatingPacing
import com.kvrae.beadsleads.presentation.FakeRating
import com.kvrae.beadsleads.presentation.FakeRatingPacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val stats = FakeStats()
    private val games = FakeGames()
    private val effects = mutableListOf<GameEffect>()
    private val ads = FakeAds()
    private val adPacing = FakeAdPacing()
    private var now = 10 * AdPacing.GAP
    private val rating = FakeRating()

    private fun test(settings: Settings = Settings(), body: TestScope.(GameViewModel) -> Unit) = runTest(main.dispatcher) {
        val vm = GameViewModel(FakeSettings(settings), stats, games, CpuPlayer(main.dispatcher), RecordResult(stats), ReviewGame(main.dispatcher), UnlockAchievements(stats, FakePuzzles(), FakeAchievements()), ads, AdBreaks(ads, adPacing) { now }, AskForRating(rating, FakeRatingPacing(), stats) { now })
        backgroundScope.launch { vm.effects.toList(effects) }
        runCurrent()
        body(vm)
    }

    private fun GameViewModel.play(bead: Int, to: Int) = send(GameIntent.Play(Move(bead, to)))

    @Test
    fun `the cpu answers after a think, not while paused`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        vm.play(0, 4)
        vm.send(GameIntent.Pause)
        advanceTimeBy(5_000)
        assertEquals(1, vm.state.value.match.moves)
        vm.send(GameIntent.Resume)
        advanceTimeBy(1_500)
        assertEquals(2, vm.state.value.match.moves)
        assertEquals(Player.One, vm.state.value.match.turn)
    }

    @Test
    fun `the timer plays a move at zero and keeps its time over a pause`() = test(Settings(timer = 10)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        advanceTimeBy(6_050)
        vm.send(GameIntent.Pause)
        advanceTimeBy(60_000)
        assertEquals(4_000, vm.clock.value)
        vm.send(GameIntent.Resume)
        advanceTimeBy(3_900)
        assertEquals(0, vm.state.value.match.moves)
        advanceTimeBy(200)
        assertEquals(1, vm.state.value.match.moves)
        assertTrue(vm.state.value.timeUp)
        assertEquals("each second is heard once", 5 + 2, effects.size)
    }

    @Test
    fun `leaving the game stops it`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu))
        vm.play(0, 4)
        vm.send(GameIntent.Leave)
        advanceTimeBy(5_000)
        assertEquals(1, vm.state.value.match.moves)
        assertEquals(GameEffect.Exit, effects.last())
    }

    @Test
    fun `a game that was left takes no more taps`() = test(Settings(timer = 10)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        vm.send(GameIntent.Leave)
        listOf(GameIntent.Leave, GameIntent.Restart, GameIntent.Pause, GameIntent.Back, GameIntent.Play(Move(0, 4))).forEach(vm::send)
        advanceTimeBy(30_000)
        assertEquals(0, vm.state.value.match.moves)
        assertFalse(vm.state.value.paused)
        assertEquals(listOf(GameEffect.Exit), effects)
    }

    @Test
    fun `back pauses, resumes, and leaves a finished game`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        vm.send(GameIntent.Back)
        assertTrue(vm.state.value.paused)
        vm.send(GameIntent.Back)
        assertFalse(vm.state.value.paused)
        listOf(0 to 0, 3 to 3, 1 to 1, 4 to 4, 2 to 2).forEach { (bead, to) -> vm.play(bead, to) }
        vm.send(GameIntent.Back)
        runCurrent()
        assertEquals(GameEffect.Exit, effects.last())
    }

    @Test
    fun `a two-player win counts in the series but not in the stats`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        listOf(0 to 0, 3 to 3, 1 to 1, 4 to 4, 2 to 2).forEach { (bead, to) -> vm.play(bead, to) }
        assertEquals(1, vm.state.value.series[Player.One])
        assertFalse(vm.state.value.resultShown)
        advanceTimeBy(2_000)
        assertTrue(vm.state.value.resultShown)
        assertEquals(Stats(), stats.stats.value)
        vm.send(GameIntent.Restart)
        assertEquals("the score stays for the next game", 1, vm.state.value.series[Player.One])
        assertFalse(vm.state.value.resultShown)
        vm.send(GameIntent.Start(Mode.VsPlayer))
        assertEquals("a new start clears it", 0, vm.state.value.series[Player.One])
    }

    /** Against the CPU, restarting asks for the level first */
    private fun GameViewModel.restartAt(level: Level) {
        send(GameIntent.Restart)
        send(GameIntent.RestartAt(level))
    }

    /** Player one wins a two-player game */
    private fun TestScope.win(vm: GameViewModel) {
        listOf(0 to 0, 3 to 3, 1 to 1, 4 to 4, 2 to 2).forEach { (bead, to) -> vm.play(bead, to) }
        advanceTimeBy(2_000)
    }

    @Test
    fun `a match ends at its target, then starts again from zero`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer, firstTo = 3))
        repeat(2) {
            win(vm)
            assertNull(vm.state.value.series.winner)
            vm.send(GameIntent.Restart)
        }
        win(vm)
        assertEquals(Player.One, vm.state.value.series.winner)
        assertNull("nothing left to continue", games.saved.value)
        vm.send(GameIntent.Restart)
        assertEquals(Series(target = 3), vm.state.value.series)
    }

    @Test
    fun `a match left between two games goes on with the next one`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer, firstTo = 3))
        win(vm)
        vm.send(GameIntent.Leave)
        runCurrent()
        vm.send(GameIntent.Continue(games.saved.value!!))
        assertEquals(0, vm.state.value.match.moves)
        assertEquals(Series(1, 0, target = 3), vm.state.value.series)
    }

    @Test
    fun `restarting in the middle of a game restarts the match`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer, firstTo = 3))
        win(vm)
        vm.send(GameIntent.Restart)
        vm.play(0, 0)
        vm.send(GameIntent.Restart)
        assertEquals(Series(target = 3), vm.state.value.series)
    }

    @Test
    fun `restarting against the cpu asks for a level, and another one starts from zero`() = test(Settings(timer = 0)) { vm ->
        val left = Match(Mode.VsCpu, Level.Easy, first = Player.One, arcade = Arcade())
        vm.send(GameIntent.Continue(SavedGame(left, Series(one = 2))))
        vm.play(0, 4)
        vm.send(GameIntent.Pause)
        vm.send(GameIntent.Restart)
        assertTrue(vm.state.value.choosingLevel)
        assertEquals("nothing lost yet", 1, vm.state.value.match.moves)
        vm.send(GameIntent.RestartAt(Level.Hard))
        with(vm.state.value) {
            assertEquals(Level.Hard, match.level)
            assertEquals(0, match.moves)
            assertTrue("still the arcade mode", match.isArcade)
            assertEquals(Series(), series)
            assertFalse(paused)
            assertFalse(choosingLevel)
        }
        advanceTimeBy(5_000)
        assertEquals("the old game's cpu move must not land here", 0, vm.state.value.match.moves)
    }

    @Test
    fun `restarting on the same level keeps the score`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Continue(SavedGame(Match(Mode.VsCpu, Level.Easy, first = Player.One), Series(one = 2))))
        vm.send(GameIntent.Restart)
        vm.send(GameIntent.RestartAt(Level.Easy))
        assertEquals(Series(one = 2), vm.state.value.series)
    }

    @Test
    fun `back from the level choice returns to the paused game`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Easy))
        vm.play(0, 4)
        vm.send(GameIntent.Pause)
        vm.send(GameIntent.Restart)
        vm.send(GameIntent.Back)
        with(vm.state.value) {
            assertFalse(choosingLevel)
            assertTrue(paused)
            assertEquals(1, match.moves)
        }
        vm.send(GameIntent.RestartAt(Level.Hard))
        assertEquals("a late tap on a closed choice", Level.Easy, vm.state.value.match.level)
    }

    @Test
    fun `the next game of a match keeps its level, a new match asks`() {
        // Player one fills the top row
        val over = listOf(0 to 0, 3 to 3, 1 to 1, 4 to 4, 2 to 2).fold(Match(Mode.VsCpu, first = Player.One)) { match, (bead, to) -> match.play(Move(bead, to)) }
        assertTrue(over.isOver)
        assertFalse(GameState(over, series = Series(one = 1, target = 3)).asksLevel)
        assertTrue(GameState(over, series = Series(one = 3, target = 3)).asksLevel)
        assertTrue(GameState(over, series = Series(one = 1)).asksLevel)
        assertFalse("against a person", GameState(Match(Mode.VsPlayer)).asksLevel)
    }

    @Test
    fun `with a fair start the first bead stays out of the center, in every game`() = test(Settings(timer = 0, fairStart = true)) { vm ->
        repeat(2) {
            vm.send(GameIntent.Start(Mode.VsPlayer))
            vm.play(0, 4)
            assertEquals(0, vm.state.value.match.moves)
            win(vm)
            assertTrue(vm.state.value.match.isOver)
        }
    }

    @Test
    fun `both players get a full counter each turn, the cpu too`() = test(Settings(timer = 10)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        advanceTimeBy(3_050)
        assertEquals(7_000, vm.clock.value)
        vm.play(0, 4)
        assertEquals(10_000, vm.clock.value)
        advanceTimeBy(450)
        assertTrue(vm.state.value.match.isCpuTurn)
        assertEquals(9_600, vm.clock.value)
        while (vm.state.value.match.isCpuTurn) advanceTimeBy(10)
        assertTrue(vm.clock.value!! >= 9_900)
        assertFalse(vm.state.value.timeUp)
    }

    @Test
    fun `without a timer nothing is played for anyone`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        advanceTimeBy(120_000)
        assertNull(vm.clock.value)
        assertEquals(0, vm.state.value.match.moves)
    }

    @Test
    fun `undo while the cpu thinks stops its move`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu))
        assertFalse(vm.state.value.canUndo)
        vm.play(0, 4)
        vm.send(GameIntent.Undo)
        advanceTimeBy(5_000)
        assertEquals(0, vm.state.value.match.moves)
        assertNull("nothing to continue", games.saved.value)
        vm.restartAt(Level.Normal)
        vm.play(0, 0)
        advanceTimeBy(1_500)
        assertEquals(2, vm.state.value.match.moves)
        vm.send(GameIntent.Undo)
        assertEquals(0, vm.state.value.match.moves)
    }

    @Test
    fun `a game left halfway can be continued, a finished one can't`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        listOf(0 to 0, 3 to 3, 1 to 1, 4 to 4).forEach { (bead, to) -> vm.play(bead, to) }
        vm.send(GameIntent.Leave)
        runCurrent()
        val saved = games.saved.value!!
        vm.send(GameIntent.Start(Mode.VsCpu))
        vm.send(GameIntent.Continue(saved))
        assertEquals(4, vm.state.value.match.moves)
        vm.play(2, 2)
        runCurrent()
        assertTrue(vm.state.value.match.isOver)
        assertNull(games.saved.value)
    }

    @Test
    fun `the review steps through a finished game and back closes it`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        vm.send(GameIntent.OpenReview)
        runCurrent()
        assertNull("not before the end", vm.state.value.review)
        listOf(0 to 0, 3 to 4, 1 to 1, 4 to 8, 2 to 2).forEach { (bead, to) -> vm.play(bead, to) }
        advanceTimeBy(2_000)
        vm.send(GameIntent.OpenReview)
        runCurrent()
        assertEquals(0, vm.state.value.review!!.match.moves)
        vm.send(GameIntent.StepReview(-1))
        repeat(4) { vm.send(GameIntent.StepReview(1)) }
        assertEquals(2, vm.state.value.review!!.move!!.better!!.to)
        repeat(4) { vm.send(GameIntent.StepReview(1)) }
        assertEquals(vm.state.value.match, vm.state.value.review!!.match)
        vm.send(GameIntent.Back)
        assertNull(vm.state.value.review)
        assertTrue(vm.state.value.active)
    }

    /** The best move for player one, then the CPU's answer */
    private fun TestScope.playBest(vm: GameViewModel) {
        vm.send(GameIntent.Play(Cpu.best(vm.state.value.match, Player.One)))
        advanceTimeBy(1_500)
    }

    @Test
    fun `a perfect game beats the hard cpu and counts`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        while (!vm.state.value.match.isOver) playBest(vm)
        assertEquals(Stats(1, mapOf(Level.Hard to 1), 1, 1), stats.stats.value)
        assertEquals("the result card reads the new streak", 1, vm.state.value.stats.streak)
    }

    private fun TestScope.askHint(vm: GameViewModel): Move? {
        vm.send(GameIntent.ShowHint)
        runCurrent()
        return vm.state.value.hint
    }

    @Test
    fun `a hint comes back after three turns`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        assertEquals(0, vm.state.value.hintWait)
        assertNotNull(askHint(vm))
        for (wait in 3 downTo 1) {
            assertEquals(wait, vm.state.value.hintWait)
            playBest(vm)
            if (wait > 1) assertNull(askHint(vm))
        }
        assertEquals(0, vm.state.value.hintWait)
        assertNotNull(askHint(vm))
    }

    @Test
    fun `undo, or leaving and continuing, doesn't bring the hint back`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        playBest(vm)
        assertNotNull(askHint(vm))
        playBest(vm)
        vm.send(GameIntent.Undo)
        assertEquals(3, vm.state.value.hintWait)
        assertNull(askHint(vm))
        vm.send(GameIntent.Leave)
        runCurrent()
        val saved = games.saved.value!!
        vm.send(GameIntent.Start(Mode.VsCpu))
        assertEquals("a new game has its hint", 0, vm.state.value.hintWait)
        vm.send(GameIntent.Continue(saved))
        assertEquals(3, vm.state.value.hintWait)
    }

    @Test
    fun `the cpu can start, and undo keeps its opening`() = test(Settings(timer = 0, starter = Starter.Cpu)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        advanceTimeBy(1_500)
        assertEquals(1, vm.state.value.match.moves)
        assertEquals(Player.One, vm.state.value.match.turn)
        assertFalse("there is no move of ours yet", vm.state.value.canUndo)
        playBest(vm)
        vm.send(GameIntent.Undo)
        assertEquals(1, vm.state.value.match.moves)
        vm.restartAt(Level.Hard)
        assertTrue(vm.state.value.match.isCpuTurn)
    }

    @Test
    fun `taking turns, each new game changes who starts`() = test(Settings(timer = 0, starter = Starter.Turns)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu))
        assertEquals(Player.One, vm.state.value.match.turn)
        vm.restartAt(Level.Normal)
        assertEquals(Player.Two, vm.state.value.match.turn)
        vm.restartAt(Level.Normal)
        assertEquals(Player.One, vm.state.value.match.turn)
    }

    @Test
    fun `hints and undo can be turned off`() = test(Settings(timer = 0, hintEvery = 0, undo = false)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu))
        assertNull(askHint(vm))
        playBest(vm)
        vm.send(GameIntent.Undo)
        assertEquals(2, vm.state.value.match.moves)
    }

    @Test
    fun `undo waits three turns, also after leaving and continuing`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        playBest(vm)
        playBest(vm)
        vm.send(GameIntent.Undo)
        assertEquals(2, vm.state.value.match.moves)
        assertEquals(3, vm.state.value.undoWait)
        playBest(vm)
        vm.send(GameIntent.Undo)
        assertEquals("a second one is ignored", 4, vm.state.value.match.moves)
        assertEquals(2, vm.state.value.undoWait)
        vm.send(GameIntent.Leave)
        runCurrent()
        val saved = games.saved.value!!
        vm.send(GameIntent.Start(Mode.VsCpu))
        assertEquals("a new game starts without a wait", 0, vm.state.value.undoWait)
        vm.send(GameIntent.Continue(saved))
        assertEquals(2, vm.state.value.undoWait)
    }

    @Test
    fun `the counter is heard in its last five seconds and at zero`() = test(Settings(timer = 10)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer))
        advanceTimeBy(10_050)
        val cues = effects.filterIsInstance<GameEffect.Feedback>().map { it.cue }
        assertEquals(listOf(Cue.Tick, Cue.Tick, Cue.TickLast, Cue.TickLast, Cue.TickLast, Cue.TimeUp, Cue.Drop), cues)
    }

    @Test
    fun `an arcade game stays one, counts apart and has no review`() = test { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer, arcade = true))
        listOf(0 to 0, 3 to 4, 1 to 1, 4 to 2, 2 to 6, 5 to 3).forEach { (bead, to) -> vm.play(bead, to) }
        vm.send(GameIntent.Play(Move(2, 8, Power.Jump)))
        assertEquals(setOf(Power.Freeze, Power.Swap), vm.state.value.match.arcade!!.one)
        vm.play(4, 5)
        advanceTimeBy(3_000)
        assertEquals(Player.Two, vm.state.value.match.winner)
        vm.send(GameIntent.OpenReview)
        runCurrent()
        assertNull(vm.state.value.review)
        vm.send(GameIntent.Restart)
        assertEquals(3, vm.state.value.match.arcade!!.one.size)
        assertEquals(0, stats.stats.value.played)
    }

    @Test
    fun `the counter waits while a power is shown`() = test(Settings(timer = 10)) { vm ->
        vm.send(GameIntent.Start(Mode.VsPlayer, arcade = true))
        listOf(0 to 0, 3 to 4, 1 to 1, 4 to 2, 2 to 6, 5 to 3).forEach { (bead, to) -> vm.play(bead, to) }
        vm.send(GameIntent.Play(Move(2, 8, Power.Jump)))
        advanceTimeBy(POWER_TIME.toLong())
        assertEquals(10_000, vm.clock.value)
        assertTrue(GameEffect.Feedback(Cue.Jump) in effects)
        advanceTimeBy(1_050)
        assertEquals(9_000, vm.clock.value)
    }

    @Test
    fun `an ad ends the undo wait, and the time stops while it's offered`() = test(Settings(timer = 10)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        playBest(vm)
        playBest(vm)
        vm.send(GameIntent.Undo)
        playBest(vm)
        assertEquals(4, vm.state.value.match.moves)
        assertTrue(vm.state.value.undoWait > 0)
        vm.send(GameIntent.OfferAd(AdOffer.Undo))
        assertEquals(AdOffer.Undo, vm.state.value.adOffer)
        val clock = vm.clock.value
        advanceTimeBy(5_000)
        assertEquals("no time runs behind the question", clock, vm.clock.value)
        vm.send(GameIntent.WatchAd)
        runCurrent()
        assertEquals(1, ads.rewarded)
        assertNull(vm.state.value.adOffer)
        assertEquals(2, vm.state.value.match.moves)
        assertEquals("and the wait starts again", 3, vm.state.value.undoWait)
        assertEquals(10_000, vm.clock.value)
    }

    @Test
    fun `an ad not watched to the end earns nothing, and can be closed`() = test(Settings(timer = 0)) { vm ->
        ads.earns = false
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        playBest(vm)
        assertNotNull(askHint(vm))
        playBest(vm)
        vm.send(GameIntent.OfferAd(AdOffer.Hint))
        vm.send(GameIntent.WatchAd)
        runCurrent()
        assertTrue(vm.state.value.adMissed)
        assertEquals(AdOffer.Hint, vm.state.value.adOffer)
        assertNull(vm.state.value.hint)
        vm.send(GameIntent.Back)
        assertNull(vm.state.value.adOffer)
        assertFalse("back closed the question, not the game", vm.state.value.paused)
    }

    @Test
    fun `an ad brings the hint at once`() = test(Settings(timer = 0)) { vm ->
        vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
        assertNotNull(askHint(vm))
        playBest(vm)
        vm.send(GameIntent.OfferAd(AdOffer.Hint))
        vm.send(GameIntent.WatchAd)
        runCurrent()
        assertNotNull(vm.state.value.hint)
        assertEquals(3, vm.state.value.hintWait)
    }

    @Test
    fun `no ad is offered without a network, nor when there is nothing to wait for`() {
        ads.canReward.value = false
        test(Settings(timer = 0)) { vm ->
            vm.send(GameIntent.Start(Mode.VsCpu, Level.Hard))
            playBest(vm)
            assertNotNull(askHint(vm))
            playBest(vm)
            assertFalse(vm.state.value.mayOffer(AdOffer.Hint))
            vm.send(GameIntent.OfferAd(AdOffer.Hint))
            assertNull(vm.state.value.adOffer)
            ads.canReward.value = true
            runCurrent()
            assertTrue(vm.state.value.mayOffer(AdOffer.Hint))
            assertFalse("undo has no wait yet", vm.state.value.mayOffer(AdOffer.Undo))
        }
    }

    @Test
    fun `an ad between games comes rarely, before the next game`() {
        stats.stats.value = Stats(played = 20)
        test(Settings(timer = 0)) { vm ->
            vm.send(GameIntent.Start(Mode.VsPlayer))
            repeat(AdPacing.EVERY - 1) {
                win(vm)
                vm.send(GameIntent.Restart)
                assertEquals(0, ads.between)
            }
            win(vm)
            vm.send(GameIntent.Restart)
            assertTrue("the next game waits for the ad", vm.state.value.match.isOver)
            runCurrent()
            assertEquals(1, ads.between)
            assertFalse(vm.state.value.match.isOver)
            assertEquals(0, adPacing.pacing.value.gamesSince)

            repeat(AdPacing.EVERY) {
                win(vm)
                vm.send(GameIntent.Restart)
                runCurrent()
            }
            assertEquals("not again so soon", 1, ads.between)
        }
    }

    @Test
    fun `beating the bot after a few wins asks for a rating, once`() {
        stats.stats.value = Stats(wins = mapOf(Level.Easy to RatingPacing.WINS))
        test(Settings(timer = 0)) { vm ->
            // Player one fills the top row with its last move
            val almost = listOf(0 to 0, 3 to 3, 1 to 1, 4 to 4).fold(Match(Mode.VsCpu, Level.Easy, first = Player.One)) { match, (bead, to) -> match.play(Move(bead, to)) }
            vm.send(GameIntent.Continue(SavedGame(almost, Series())))
            runCurrent()
            vm.play(2, 2)
            runCurrent()
            assertTrue(vm.state.value.match.isOver)
            assertEquals(1, rating.asked)
            vm.send(GameIntent.Continue(SavedGame(almost, Series())))
            runCurrent()
            vm.play(2, 2)
            runCurrent()
            assertEquals("not again so soon", 1, rating.asked)
        }
    }

    @Test
    fun `no ad between games once ads are removed`() {
        stats.stats.value = Stats(played = 20)
        adPacing.pacing.value = AdPacing(adFree = true)
        test(Settings(timer = 0)) { vm ->
            vm.send(GameIntent.Start(Mode.VsPlayer))
            repeat(AdPacing.EVERY * 2) {
                win(vm)
                vm.send(GameIntent.Restart)
                runCurrent()
            }
            assertEquals(0, ads.between)
        }
    }
}
