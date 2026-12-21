package com.kvrae.beadsleads.store

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.kvrae.beadsleads.domain.game.Arcade
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.presentation.game.GameScreen
import com.kvrae.beadsleads.presentation.game.GameState
import com.kvrae.beadsleads.presentation.locale.Localized
import com.kvrae.beadsleads.presentation.menu.MenuPanel
import com.kvrae.beadsleads.presentation.menu.MenuScreen
import com.kvrae.beadsleads.presentation.menu.MenuState
import com.kvrae.beadsleads.presentation.theme.LocalBeads
import com.kvrae.beadsleads.presentation.theme.palette
import com.kvrae.beadsleads.presentation.tutorial.TutorialScreen
import com.kvrae.beadsleads.presentation.tutorial.TutorialState
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The real screens, in the states the store screenshots show, drawn at 1080 × 1920 into store/screenshots/raw.
 * Only with -PstoreShots: store/screenshots/make.py then puts them on their cards.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class StoreShots {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private class Shot(val name: String, val settings: Settings, val content: @Composable () -> Unit)

    /** The opening, each player's beads down, then a slide each: the player's turn */
    private fun opened(match: Match) = listOf(Move(0, 0), Move(3, 4), Move(1, 8), Move(4, 2), Move(2, 6), Move(5, 7), Move(1, 5))
        .fold(match, Match::play)

    private val shots: List<Shot> = run {
        val clock = MutableStateFlow<Int?>(13_000)
        val classic = Settings(timer = 20)
        val game = opened(Match(Mode.VsCpu, Level.Normal)).play(Move(5, 8))
        val arcade = opened(Match(Mode.VsCpu, Level.Normal, arcade = Arcade())).play(Move(0, 0, Power.Freeze))
        val looks = Settings(timer = 0, background = Background.Night, beadColors = BeadColors.Royal, board = BoardStyle.Ice, marks = true, nameOne = "Lina", nameTwo = "Sami")
        val together = opened(Match(Mode.VsPlayer, first = Player.One)).play(Move(5, 8))
        val puzzles = runBlocking { FindPuzzle().collection() }.map { it.moves }
        listOf(
            Shot("1-game", classic) {
                GameScreen(GameState(game, active = true, series = Series(2, 1), settings = classic, hint = game.allMoves(Player.One).first { it.power == null }), clock) {}
            },
            Shot("2-arcade", classic.copy(background = Background.Garden)) {
                GameScreen(GameState(arcade, active = true, series = Series(1, 1), settings = classic.copy(background = Background.Garden)), clock) {}
            },
            Shot("3-puzzles", Settings()) {
                MenuScreen(MenuState(panel = MenuPanel.Puzzles, puzzleMoves = puzzles, collection = PuzzleCollection(solved = (0..13).toSet() - 9, perfect = setOf(0, 1, 2, 4, 5, 7, 8, 11))), {})
            },
            Shot("4-learn", Settings()) { TutorialScreen(TutorialState(), {}) },
            Shot("5-looks", looks) { GameScreen(GameState(together, active = true, series = Series(3, 2), settings = looks), clock) {} },
            Shot("6-achievements", Settings()) {
                MenuScreen(MenuState(panel = MenuPanel.Achievements, unlocked = setOf(Achievement.FirstWin, Achievement.FirstPuzzle, Achievement.TenWins)), {})
            },
        )
    }

    @Test
    fun render() {
        val out = System.getProperty("storeShots").orEmpty()
        assumeTrue("Run with -PstoreShots", out.isNotEmpty())
        var shown by mutableStateOf(shots.first() to Language.English)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val (shot, language) = shown
            key(shot.name, language) {
                CompositionLocalProvider(LocalInspectionMode provides true, LocalBeads provides shot.settings.beadColors.palette.copy(marks = shot.settings.marks)) {
                    Localized(language) { shot.content() }
                }
            }
        }
        for ((language, folder) in listOf(Language.English to "en", Language.French to "fr", Language.Arabic to "ar")) {
            for (shot in shots) {
                shown = shot to language
                // Past every entrance and bounce
                compose.mainClock.advanceTimeBy(4_000)
                val view = compose.activity.window.decorView
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(out, folder).apply { mkdirs() }.resolve("${shot.name}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
