package com.kvrae.beadsleads.presentation.tutorial

import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Lesson
import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.MainDispatcherRule
import com.kvrae.beadsleads.presentation.feedback.Cue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TutorialViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val vm by lazy { TutorialViewModel(FakeSettings()) }

    private fun solve() {
        vm.send(TutorialIntent.Play(vm.state.value.lesson.solution))
        assertTrue(vm.state.value.solved)
    }

    @Test
    fun `solving every lesson finishes, and again starts over`() {
        Lesson.entries.forEach {
            assertEquals(it, vm.state.value.lesson)
            assertFalse(vm.state.value.solved)
            solve()
            vm.send(TutorialIntent.Next)
        }
        assertTrue(vm.state.value.finished)
        vm.send(TutorialIntent.Start)
        assertEquals(TutorialState(), vm.state.value)
    }

    @Test
    fun `a lesson can't be skipped before it is solved`() {
        vm.send(TutorialIntent.Next)
        assertEquals(Lesson.Place, vm.state.value.lesson)
    }

    @Test
    fun `a miss puts the bead back and shows the way`() = runTest(main.dispatcher) {
        repeat(2) {
            solve()
            vm.send(TutorialIntent.Next)
        }
        assertFalse("first try without help", vm.state.value.showing)
        vm.send(TutorialIntent.Play(Move(2, 6)))
        with(vm.state.value) {
            assertTrue(missed && showing && !solved)
            assertEquals(Lesson.Block.start, match)
        }
        repeat(2) { assertEquals(TutorialEffect.Feedback(Cue.Drop), vm.effects.first()) }
        assertEquals(TutorialEffect.Feedback(Cue.Fail), vm.effects.first())
        solve()
        assertFalse(vm.state.value.missed)
    }
}
