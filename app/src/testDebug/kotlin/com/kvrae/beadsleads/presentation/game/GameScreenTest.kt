package com.kvrae.beadsleads.presentation.game

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.RecordResult
import com.kvrae.beadsleads.domain.usecase.ReviewGame
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.domain.ads.AdBreaks
import com.kvrae.beadsleads.domain.ads.NoAds
import com.kvrae.beadsleads.presentation.FakeAchievements
import com.kvrae.beadsleads.presentation.FakeAdPacing
import com.kvrae.beadsleads.presentation.FakeGames
import com.kvrae.beadsleads.presentation.FakePuzzles
import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.FakeStats
import com.kvrae.beadsleads.domain.rating.AskForRating
import com.kvrae.beadsleads.domain.rating.NoRating
import com.kvrae.beadsleads.presentation.FakeRatingPacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real screen and ViewModel, with fake storage: what a player taps and then sees */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class GameScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val stats = FakeStats()

    /** No timer, and two players unless a test needs the CPU, so nothing moves unless the test does it */
    private fun start(mode: Mode = Mode.VsPlayer, settings: Settings = Settings(timer = 0)) {
        val vm = GameViewModel(
            FakeSettings(settings), stats, FakeGames(), CpuPlayer(), RecordResult(stats), ReviewGame(),
            UnlockAchievements(stats, FakePuzzles(), FakeAchievements()), NoAds, AdBreaks(NoAds, FakeAdPacing()) { 0L },
            AskForRating(NoRating, FakeRatingPacing(), stats) { 0L },
        )
        compose.setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            GameScreen(state, vm.clock, vm::send)
        }
        compose.runOnIdle { vm.send(GameIntent.Start(mode)) }
    }

    private fun bead(player: Int, number: Int) = compose.onNodeWithContentDescription("Player $player, bead $number")
    private fun point(number: Int) = compose.onNodeWithContentDescription("Point $number")

    @Test
    fun `a bead tapped and then a point puts the bead there`() {
        start()
        bead(1, 1).assert(hasStateDescription("In the tray"))

        bead(1, 1).performClick()
        point(5).performClick()

        bead(1, 1).assert(hasStateDescription("On point 5"))
    }

    private fun centerOf(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot.center

    @Test
    fun `a finger tapping a bead and then a point puts the bead there`() {
        start()

        bead(1, 1).performTouchInput { click() }
        point(5).performTouchInput { click() }

        bead(1, 1).assert(hasStateDescription("On point 5"))
    }

    @Test
    fun `a bead dragged onto a point lands there`() {
        start()
        // The open points only show with a bead in hand: pick it up to find where point 5 is, and put it back
        bead(1, 1).performTouchInput { click() }
        val to = centerOf(point(5))
        bead(1, 1).performTouchInput { click() }
        val from = centerOf(bead(1, 1))

        compose.onRoot().performTouchInput {
            down(from)
            repeat(10) { moveTo(from + (to - from) * ((it + 1) / 10f)) }
            up()
        }

        bead(1, 1).assert(hasStateDescription("On point 5"))
    }

    @Test
    fun `the pause menu explains a fair start, in a game that has one`() {
        start(settings = Settings(timer = 0, fairStart = true))
        compose.onNodeWithContentDescription("Pause").performClick()
        compose.onNodeWithText("Fair start is on").assertIsDisplayed()
    }

    @Test
    fun `without a fair start the pause menu doesn't mention it`() {
        start()
        compose.onNodeWithContentDescription("Pause").performClick()
        compose.onNodeWithText("Fair start is on").assertDoesNotExist()
    }

    @Test
    fun `restart offers the levels, and starts on the one tapped`() {
        start(Mode.VsCpu)
        compose.onNodeWithContentDescription("Pause").performClick()
        compose.onNodeWithText("RESTART").performClick()
        compose.onNodeWithText("BOT LEVEL").assertExists()

        // The only HARD on screen until then is the button
        compose.onNodeWithText("HARD").performClick()

        compose.onNodeWithText("BOT LEVEL").assertDoesNotExist()
        compose.onNodeWithText("HARD").assertExists()
    }
}
