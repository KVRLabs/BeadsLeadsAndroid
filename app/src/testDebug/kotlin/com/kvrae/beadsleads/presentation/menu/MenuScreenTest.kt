package com.kvrae.beadsleads.presentation.menu

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.beadsleads.domain.ads.NoPurchases
import com.kvrae.beadsleads.domain.ads.NoAds
import com.kvrae.beadsleads.presentation.FakeShop
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.FakeAchievements
import com.kvrae.beadsleads.presentation.FakeAdPacing
import com.kvrae.beadsleads.presentation.FakeGames
import com.kvrae.beadsleads.presentation.FakePuzzles
import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.FakeStats
import com.kvrae.beadsleads.presentation.locale.Localized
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

    @Test
    fun `the settings open the privacy policy, in the game's language`() {
        var language by mutableStateOf(Language.English)
        val opened = mutableListOf<String>()
        val browser = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                Localized(language) { MenuScreen(MenuState(panel = MenuPanel.Settings)) {} }
            }
        }

        compose.onNodeWithText("PRIVACY POLICY").performScrollTo().performClick()
        language = Language.French
        compose.onNodeWithText("POLITIQUE DE CONFIDENTIALITÉ").performScrollTo().performClick()
        language = Language.Arabic
        compose.onNodeWithText("سياسة الخصوصية").performScrollTo().performClick()

        val site = "https://kvrlabs.github.io/BeadsLeadsAndroid"
        assertEquals(listOf("$site/privacy/", "$site/fr/privacy/", "$site/ar/privacy/"), opened)
    }

    @Test
    fun `picking classic on the main menu suggests the tutorial, and skip goes on to the modes`() {
        val stats = FakeStats()
        val puzzles = FakePuzzles()
        val achievements = FakeAchievements()
        val vm = MenuViewModel(FakeSettings(), stats, FakeGames(), puzzles, achievements, UnlockAchievements(stats, puzzles, achievements), FindPuzzle(), NoPurchases, FakeAdPacing(), NoAds, FakeShop()) { 0L }
        compose.setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            MenuScreen(state, vm::send)
        }

        compose.onNodeWithText("CLASSIC").performClick()
        compose.onNodeWithText("NEW HERE?").assertIsDisplayed()

        compose.onNodeWithText("SKIP").performClick()
        compose.onNodeWithText("NEW HERE?").assertDoesNotExist()
        compose.onNodeWithText("VS. BOT").assertExists()
    }
}
