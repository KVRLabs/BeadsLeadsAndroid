package com.kvrae.beadsleads.presentation.puzzle

import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Puzzles
import com.kvrae.beadsleads.domain.game.isFastest
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.FakeAchievements
import com.kvrae.beadsleads.presentation.FakePuzzles
import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.FakeStats
import com.kvrae.beadsleads.presentation.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PuzzleViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val puzzles = FakePuzzles()

    private fun test(body: TestScope.(PuzzleViewModel) -> Unit) = runTest(main.dispatcher) {
        val unlock = UnlockAchievements(FakeStats(), puzzles, FakeAchievements())
        val vm = PuzzleViewModel(FakeSettings(), puzzles, FindPuzzle(main.dispatcher), CpuPlayer(main.dispatcher), unlock) { DAY }
        vm.send(PuzzleIntent.Start())
        runCurrent()
        body(vm)
    }

    private fun PuzzleViewModel.moves(right: Boolean) =
        state.value.match!!.let { match -> match.beads.movesOf(Player.One).filter { match.isFastest(it) == right } }

    private fun TestScope.solve(vm: PuzzleViewModel) = repeat(vm.state.value.left) {
        vm.send(PuzzleIntent.Play(vm.moves(right = true).first()))
        advanceTimeBy(2_000)
    }

    @Test
    fun `the right moves solve it, once a day`() = test { vm ->
        solve(vm)
        assertTrue(vm.state.value.solved)
        assertTrue(vm.state.value.perfect)
        assertEquals(listOf(Achievement.FirstPuzzle), vm.state.value.unlocked)
        val once = PuzzleProgress(1, 1, DAY, 1, 1)
        assertEquals(once, puzzles.progress.value)
        vm.send(PuzzleIntent.Start())
        runCurrent()
        assertFalse(vm.state.value.solved)
        solve(vm)
        assertEquals(once, puzzles.progress.value)
    }

    @Test
    fun `a puzzle of the collection earns its star, not a day`() = test { vm ->
        vm.send(PuzzleIntent.Start(2))
        runCurrent()
        assertTrue(vm.state.value.hasNext)
        solve(vm)
        assertEquals(PuzzleCollection(setOf(2), setOf(2)), puzzles.collection.value)
        assertEquals(PuzzleProgress(), puzzles.progress.value)
        vm.send(PuzzleIntent.Start(Puzzles.count - 1))
        runCurrent()
        assertFalse(vm.state.value.hasNext)
    }

    @Test
    fun `a wrong move goes back and costs the perfect solution`() = test { vm ->
        val start = vm.state.value.match
        vm.send(PuzzleIntent.Play(vm.moves(right = false).first()))
        assertEquals(start, vm.state.value.match)
        assertTrue(vm.state.value.missed)
        solve(vm)
        assertEquals(PuzzleProgress(1, 0, DAY, 1, 1), puzzles.progress.value)
    }

    @Test
    fun `help shows the right move until it is played`() = test { vm ->
        vm.send(PuzzleIntent.ShowMe)
        assertEquals(vm.moves(right = true).first(), vm.state.value.shown)
        assertFalse(vm.state.value.perfect)
        vm.send(PuzzleIntent.Play(vm.state.value.shown!!))
        assertNull(vm.state.value.shown)
    }

    @Test
    fun `it is kept even if the player leaves before the card shows`() = test { vm ->
        repeat(vm.state.value.left) {
            vm.send(PuzzleIntent.Play(vm.moves(right = true).first()))
            if (!vm.state.value.match!!.isOver) advanceTimeBy(2_000)
        }
        vm.send(PuzzleIntent.Leave)
        advanceTimeBy(5_000)
        assertFalse(vm.state.value.solved)
        assertNotNull(puzzles.progress.value.lastDay)
    }

    private companion object {
        const val DAY = 20_800L
    }
}
