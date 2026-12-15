package com.kvrae.beadsleads.presentation.app

import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `the intro only leads to the menu once`() {
        val vm = AppViewModel(FakeSettings())
        vm.send(AppIntent.IntroDone)
        assertEquals(Screen.Menu, vm.state.value.screen)
        vm.send(AppIntent.ShowGame)
        vm.send(AppIntent.IntroDone)
        assertEquals(Screen.Game, vm.state.value.screen)
    }
}
