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
import com.kvrae.beadsleads.domain.model.Lesson
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.presentation.feedback.cue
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
 * The real screens of the promotional video, played out frame by frame at 30 per second into store/video/raw: one
 * folder of frames per clip, with cues.txt saying on which frame each of the game's sounds plays.
 * Only with -PstoreVideo: store/video/make.py then puts the clips in their scenes and adds the sound.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class StoreVideo {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf(Settings())
    private var content by mutableStateOf<@Composable () -> Unit>({})
    private var take by mutableStateOf(0)

    private inner class Recorder(private val folder: File) {
        var frame = 0
        private val cues = StringBuilder()
        private var elapsed = 0L

        fun cue(name: String) {
            cues.append("$frame $name\n")
        }

        /** Plays on for [millis], drawing a frame every thirtieth of a second */
        fun hold(millis: Int) = repeat((millis * FPS + 500) / 1000) {
            val next = (frame + 1) * 1000L / FPS
            compose.mainClock.advanceTimeBy(next - elapsed)
            elapsed = next
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            folder.resolve("%04d.png".format(frame)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            frame++
        }

        fun done() = folder.resolve("cues.txt").writeText(cues.toString())
    }

    private fun clip(out: File, name: String, looks: Settings, play: Recorder.() -> Unit) {
        val folder = out.resolve(name).apply { deleteRecursively(); mkdirs() }
        settings = looks
        content = {}
        take++
        compose.mainClock.advanceTimeBy(100)
        Recorder(folder).apply {
            play()
            done()
        }
    }

    /** A game: [moves] are played one after another, each held for its time */
    private fun Recorder.game(start: GameState, clock: MutableStateFlow<Int?>, vararg moves: Pair<Move, Int>, lead: Int, tail: Int) {
        var state by mutableStateOf(start)
        content = { GameScreen(state, clock) {} }
        hold(lead)
        for ((move, time) in moves) {
            val match = state.match.play(move)
            state = state.copy(match = match, series = state.series.plus(match.winner))
            cue(move.cue.name)
            if (match.isOver) {
                hold(400)
                cue("GameOver")
                hold(time - 400)
            } else {
                hold(time)
            }
        }
        hold(tail)
    }

    private fun placed(match: Match, vararg moves: Move) = moves.fold(match, Match::play)

    @Test
    fun render() {
        val out = System.getProperty("storeVideo").orEmpty()
        assumeTrue("Run with -PstoreVideo", out.isNotEmpty())
        val root = File(out)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            key(take) {
                CompositionLocalProvider(LocalInspectionMode provides true, LocalBeads provides settings.beadColors.palette.copy(marks = settings.marks)) {
                    Localized(Language.English) { content() }
                }
            }
        }
        val classic = Settings(timer = 20)

        // Three beads, one line: a game between two people, won by a slide after a fork
        clip(root, "game", classic) {
            val clock = MutableStateFlow<Int?>(20_000)
            game(
                GameState(Match(Mode.VsPlayer, first = Player.One), active = true, settings = classic), clock,
                Move(0, 0) to 550, Move(3, 1) to 550, Move(1, 5) to 550, Move(4, 2) to 550, Move(2, 4) to 650, Move(5, 3) to 650, Move(1, 8) to 1600,
                lead = 500, tail = 0,
            )
        }

        // Against the bot, which thinks before each answer
        clip(root, "bot", classic) {
            val clock = MutableStateFlow<Int?>(20_000)
            game(
                GameState(Match(Mode.VsCpu, Level.Hard), active = true, series = Series(1, 1), settings = classic), clock,
                Move(0, 4) to 800, Move(3, 0) to 600, Move(1, 2) to 800, Move(4, 6) to 700,
                lead = 400, tail = 0,
            )
        }

        // Arcade: a jump, a freeze and a swap set up the win
        val garden = classic.copy(background = Background.Garden)
        clip(root, "arcade", garden) {
            val clock = MutableStateFlow<Int?>(20_000)
            val start = placed(Match(Mode.VsCpu, Level.Normal, arcade = Arcade()), Move(0, 0), Move(3, 2), Move(1, 1), Move(4, 4), Move(2, 3), Move(5, 5))
            game(
                GameState(start, active = true, series = Series(1, 0), settings = garden), clock,
                Move(0, 6, Power.Jump) to 1300, Move(4, 0) to 650,
                Move(3, 2, Power.Freeze) to 1300, Move(5, 4) to 650,
                Move(1, 2, Power.Swap) to 1300, Move(5, 5) to 650,
                Move(2, 4) to 1500,
                lead = 400, tail = 0,
            )
        }

        // A puzzle every day: the main menu, then the collection
        val puzzles = runBlocking { FindPuzzle().collection() }.map { it.moves }
        clip(root, "puzzles", Settings()) {
            var state by mutableStateOf(MenuState())
            content = { MenuScreen(state, {}) }
            hold(700)
            cue("Click")
            state = MenuState(panel = MenuPanel.Puzzles, puzzleMoves = puzzles, collection = PuzzleCollection(solved = (0..13).toSet() - 9, perfect = setOf(0, 1, 2, 4, 5, 7, 8, 11)))
            hold(2800)
        }

        // Learn by playing: the finger shows the move, then it's played
        clip(root, "learn", Settings()) {
            var state by mutableStateOf(TutorialState())
            content = { TutorialScreen(state, {}) }
            hold(2000)
            state = state.copy(match = state.match.play(Lesson.Place.solution), solved = true, showing = false)
            cue("Drop")
            hold(1500)
        }

        // Make it yours: three looks playing the same slide
        val looks = listOf(
            Settings(timer = 0, background = Background.Night, beadColors = BeadColors.Royal, board = BoardStyle.Ice),
            Settings(timer = 0, background = Background.Ocean, beadColors = BeadColors.Berry, board = BoardStyle.Walnut),
            Settings(timer = 0, background = Background.Aurora, beadColors = BeadColors.Jungle, board = BoardStyle.Mint),
        )
        looks.forEachIndexed { i, look ->
            clip(root, "looks-${i + 1}", look) {
                val clock = MutableStateFlow<Int?>(null)
                val start = placed(Match(Mode.VsPlayer, first = Player.One), Move(0, 0), Move(3, 1), Move(1, 5), Move(4, 2), Move(2, 4), Move(5, 3))
                game(GameState(start, active = true, series = Series(2, 1), settings = look), clock, Move(1, 8) to 2000, lead = 400 + i * 250, tail = 1100 - i * 250)
            }
        }

        // Achievements: the main menu, then the trophies and the looks they bring
        clip(root, "achievements", Settings()) {
            var state by mutableStateOf(MenuState())
            content = { MenuScreen(state, {}) }
            hold(700)
            cue("Click")
            state = MenuState(panel = MenuPanel.Achievements, unlocked = setOf(Achievement.FirstWin, Achievement.FirstPuzzle, Achievement.TenWins, Achievement.BeatHard))
            hold(2800)
        }
    }

    private companion object {
        const val FPS = 30
    }
}
