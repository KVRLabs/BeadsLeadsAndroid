package com.kvrae.beadsleads

import com.kvrae.beadsleads.data.GameStore
import com.kvrae.beadsleads.data.Saved
import com.kvrae.beadsleads.data.Settings
import com.kvrae.beadsleads.data.Stats
import com.kvrae.beadsleads.game.Level
import com.kvrae.beadsleads.game.Mode
import com.kvrae.beadsleads.game.Move
import com.kvrae.beadsleads.game.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private class FakeStore(settings: Settings) : GameStore {
        override val saved = MutableStateFlow(Saved(settings))
        override suspend fun update(change: (Saved) -> Saved) = saved.update(change)
    }

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(settings: Settings = Settings(), body: TestScope.(GameViewModel, FakeStore) -> Unit) = runTest(dispatcher) {
        val store = FakeStore(settings)
        val vm = GameViewModel(store, dispatcher)
        runCurrent()
        body(vm, store)
    }

    @Test
    fun `the cpu answers after a think, not while paused`() = test { vm, _ ->
        vm.start(Mode.VsCpu, Level.Hard)
        vm.play(Move(0, 4))
        vm.setPaused(true)
        advanceTimeBy(5_000)
        assertEquals(1, vm.state.value.match.moves)
        vm.setPaused(false)
        advanceTimeBy(1_500)
        assertEquals(2, vm.state.value.match.moves)
        assertEquals(Player.One, vm.state.value.match.turn)
    }

    @Test
    fun `the timer plays a move at zero and keeps its time over a pause`() = test(Settings(timer = 10)) { vm, _ ->
        vm.start(Mode.VsPlayer)
        advanceTimeBy(6_050)
        vm.setPaused(true)
        advanceTimeBy(60_000)
        assertEquals(4_000, vm.clock.value)
        vm.setPaused(false)
        advanceTimeBy(3_900)
        assertEquals(0, vm.state.value.match.moves)
        advanceTimeBy(200)
        assertEquals(1, vm.state.value.match.moves)
        assertTrue(vm.state.value.timeUp)
    }

    @Test
    fun `leaving the game stops it`() = test { vm, _ ->
        vm.start(Mode.VsCpu)
        vm.play(Move(0, 4))
        vm.leaveGame()
        advanceTimeBy(5_000)
        assertEquals(1, vm.state.value.match.moves)
    }

    @Test
    fun `a two-player win counts in the series but not in the stats`() = test { vm, store ->
        vm.start(Mode.VsPlayer)
        listOf(Move(0, 0), Move(3, 3), Move(1, 1), Move(4, 4), Move(2, 2)).forEach(vm::play)
        assertEquals(1, vm.state.value.series[Player.One])
        assertFalse(vm.state.value.resultShown)
        advanceTimeBy(2_000)
        assertTrue(vm.state.value.resultShown)
        assertEquals(Stats(), store.saved.value.stats)
        vm.restart()
        assertEquals("the score stays for the next game", 1, vm.state.value.series[Player.One])
        assertFalse(vm.state.value.resultShown)
    }

    @Test
    fun `following the hints beats the hard cpu`() = test { vm, store ->
        vm.start(Mode.VsCpu, Level.Hard)
        while (!vm.state.value.match.isOver) {
            vm.showHint()
            runCurrent()
            val hint = vm.state.value.hint
            assertNotNull(hint)
            vm.play(hint!!)
            assertNull(vm.state.value.hint)
            advanceTimeBy(1_500)
        }
        assertEquals(Stats(1, mapOf(Level.Hard to 1), 1, 1), store.saved.value.stats)
    }
}
