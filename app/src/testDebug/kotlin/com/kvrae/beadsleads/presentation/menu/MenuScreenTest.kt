package com.kvrae.beadsleads.presentation.menu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** On a small phone, where the long panels scroll */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class MenuScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the long panels keep their back button on screen, without scrolling`() {
        var shown by mutableStateOf(MenuPanel.Settings)
        val sent = mutableListOf<MenuIntent>()
        compose.setContent { MenuScreen(MenuState(panel = shown, puzzleMoves = List(40) { 3 + it / 10 }), sent::add) }

        listOf(MenuPanel.Level, MenuPanel.Players, MenuPanel.Settings, MenuPanel.Puzzles, MenuPanel.Stats, MenuPanel.Achievements).forEach { panel ->
            shown = panel
            sent.clear()

            compose.onNodeWithText("BACK").assertIsDisplayed().performClick()

            assertEquals(panel.name, listOf(MenuIntent.Back), sent)
        }
    }

    @Test
    fun `the fair start is set where the game is chosen, and says what it does`() {
        val sent = mutableListOf<MenuIntent>()
        compose.setContent { MenuScreen(MenuState(panel = MenuPanel.Level), sent::add) }

        compose.onNodeWithText("FAIR START").assertExists().performClick()

        assertEquals(listOf(MenuIntent.SetFairStart(true)), sent)
    }
}
