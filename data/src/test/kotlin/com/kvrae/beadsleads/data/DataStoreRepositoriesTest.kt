package com.kvrae.beadsleads.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kvrae.beadsleads.domain.ads.AdPacing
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
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.Stats
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.kvrae.beadsleads.domain.rating.RatingPacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreRepositoriesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val store by lazy { PreferenceDataStoreFactory.create { File(folder.root, "test.preferences_pb") } }

    /** The keys are spelled out here on purpose: this is the format of version 2.0.0 */
    @Test
    fun `reads what earlier versions saved`() = runTest {
        store.edit { p ->
            p[booleanPreferencesKey("sound")] = false
            p[booleanPreferencesKey("vibration")] = false
            p[intPreferencesKey("bead_colors")] = 1
            p[intPreferencesKey("background")] = 1
            p[intPreferencesKey("timer")] = 20
            p[intPreferencesKey("played")] = 9
            p[intPreferencesKey("wins_Easy")] = 3
            p[intPreferencesKey("wins_Normal")] = 2
            p[intPreferencesKey("wins_Hard")] = 1
            p[intPreferencesKey("streak")] = 2
            p[intPreferencesKey("best_streak")] = 4
        }
        assertEquals(
            Settings(sound = false, vibration = false, BeadColors.Lemon, Background.Garden, timer = 20),
            DataStoreSettingsRepository(store).settings.first(),
        )
        assertEquals(
            Stats(9, mapOf(Level.Easy to 3, Level.Normal to 2, Level.Hard to 1), streak = 2, bestStreak = 4),
            DataStoreStatsRepository(store).stats.first(),
        )
    }

    @Test
    fun `the old timer's off becomes the default, a new off stays off`() = runTest {
        val settings = DataStoreSettingsRepository(store)
        store.edit { it[intPreferencesKey("timer")] = 0 }
        assertEquals(Settings().timer, settings.settings.first().timer)
        settings.update { it.copy(timer = 0) }
        assertEquals(0, settings.settings.first().timer)
    }

    @Test
    fun `settings and stats share the file without touching each other`() = runTest {
        val settings = DataStoreSettingsRepository(store)
        val stats = DataStoreStatsRepository(store)
        assertEquals(Settings(), settings.settings.first())
        settings.update { it.copy(timer = 10) }
        stats.update { it.plus(Level.Hard, won = true) }
        settings.update { it.copy(sound = false, language = Language.Arabic) }
        assertEquals(Settings(sound = false, timer = 10, language = Language.Arabic), settings.settings.first())
        assertEquals(1, stats.stats.first().wins[Level.Hard])
        stats.update { Stats() }
        assertEquals(0, stats.stats.first().won)
        assertEquals(10, settings.settings.first().timer)
    }

    @Test
    fun `the tutorial is suggested on a new install, and after an update from 2_0_0`() = runTest {
        val settings = DataStoreSettingsRepository(store)
        assertTrue(settings.settings.first().tutorialOffer)
        // 2.0.0 saved every setting it had, and this one wasn't among them
        store.edit { it[booleanPreferencesKey("sound")] = false }
        assertTrue(settings.settings.first().tutorialOffer)
    }

    @Test
    fun `every setting comes back`() = runTest {
        val settings = DataStoreSettingsRepository(store)
        val all = Settings(
            sound = false, vibration = false, BeadColors.Royal, Background.Night, timer = 30,
            BoardStyle.Ice, Starter.Turns, hintEvery = 5, undo = false, Language.French,
            firstTo = 5, nameOne = "Lina", nameTwo = "علي", fairStart = true, marks = true, tutorialOffer = false,
        )
        settings.update { all }
        assertEquals(all, settings.settings.first())
    }

    @Test
    fun `an unfinished game comes back as it was`() = runTest {
        val games = DataStoreGameRepository(store)
        assertNull(games.saved.first())
        val match = Match.replay(Mode.VsCpu, Level.Hard, listOf(Move(0, 4), Move(3, 1), Move(2, 8)))
        games.save(SavedGame(match, Series(2, 1), hintReadyAt = 6, undoReadyAt = 9))
        assertEquals(SavedGame(match, Series(2, 1), hintReadyAt = 6, undoReadyAt = 9), games.saved.first())
        games.save(null)
        assertNull(games.saved.first())
    }

    @Test
    fun `a match comes back between two games, with who starts the next one`() = runTest {
        val games = DataStoreGameRepository(store)
        listOf(
            SavedGame(Match(Mode.VsCpu, Level.Hard, first = Player.Two), Series(1, 2, target = 3)),
            SavedGame(Match(Mode.VsPlayer, fairStart = true), Series(0, 1, target = 5)),
        ).forEach {
            games.save(it)
            assertEquals(it, games.saved.first())
        }
    }

    @Test
    fun `an arcade game comes back with the powers already used`() = runTest {
        val games = DataStoreGameRepository(store)
        val moves = listOf(Move(0, 0), Move(3, 4), Move(1, 1), Move(4, 2), Move(2, 6), Move(5, 3), Move(2, 8, Power.Jump), Move(0, 0, Power.Freeze))
        val game = SavedGame(Match.replay(Mode.VsCpu, Level.Easy, moves, arcade = true), Series())
        assertEquals(setOf(Power.Freeze, Power.Swap), game.match.arcade!!.one)
        games.save(game)
        assertEquals(game, games.saved.first())
    }

    @Test
    fun `puzzles and achievements are kept, and an achievement is only new once`() = runTest {
        val puzzles = DataStorePuzzleRepository(store)
        assertEquals(PuzzleProgress(), puzzles.progress.first())
        puzzles.update { it.plus(100, perfect = true) }
        puzzles.update { it.plus(101, perfect = false) }
        assertEquals(PuzzleProgress(2, 1, 101, 2, 2), puzzles.progress.first())

        puzzles.solve(3, perfect = true)
        puzzles.solve(3, perfect = false)
        puzzles.solve(12, perfect = false)
        assertEquals(PuzzleCollection(setOf(3, 12), setOf(3)), puzzles.collection.first())

        val achievements = DataStoreAchievementRepository(store)
        assertEquals(listOf(Achievement.FirstWin), achievements.add(listOf(Achievement.FirstWin)))
        assertEquals(listOf(Achievement.BeatHard), achievements.add(listOf(Achievement.FirstWin, Achievement.BeatHard)))
        assertEquals(setOf(Achievement.FirstWin, Achievement.BeatHard), achievements.unlocked.first())
    }

    @Test
    fun `a damaged or finished game is not continued`() = runTest {
        val games = DataStoreGameRepository(store)
        listOf("", "nonsense", "VsCpu|Hard|0|0|", "VsCpu|Hard|3|0||0|0|3|One", "VsCpu|Hard|0|0|0-4 3-4", "VsCpu|Hard|0|0|9-4", "VsPlayer|Normal|0|0|0-0 3-3 1-1 4-4 2-2").forEach { text ->
            store.edit { it[stringPreferencesKey("game")] = text }
            assertNull(text, games.saved.first())
        }
    }

    @Test
    fun `ad pacing starts with ads and none shown, and keeps what changes`() = runTest {
        val ads = DataStoreAdRepository(store)
        assertEquals(AdPacing(), ads.pacing.first())
        ads.update { it.copy(gamesSince = 2, lastAt = 1_000) }
        ads.update { it.copy(adFree = true) }
        assertEquals(AdPacing(adFree = true, gamesSince = 2, lastAt = 1_000), ads.pacing.first())
    }

    @Test
    fun `ads watched for looks add up, each on its own`() = runTest {
        val shop = DataStoreShopRepository(store)
        assertEquals(emptyMap<Any, Int>(), shop.watched.first())
        shop.addWatched(BoardStyle.Neon)
        assertEquals(2, shop.addWatched(BoardStyle.Neon))
        shop.addWatched(BeadColors.Galaxy)
        assertEquals(mapOf(BoardStyle.Neon to 2, BeadColors.Galaxy to 1), shop.watched.first())
        // A challenge reached unlocks it, and never takes ads away
        shop.atLeast(BeadColors.Galaxy, 4)
        shop.atLeast(BoardStyle.Neon, 1)
        assertEquals(mapOf(BoardStyle.Neon to 2, BeadColors.Galaxy to 4), shop.watched.first())
    }

    @Test
    fun `the rating pacing starts never asked, and keeps each ask`() = runTest {
        val rating = DataStoreRatingRepository(store)
        assertEquals(RatingPacing(), rating.pacing.first())
        rating.update { it.copy(asked = 1, lastAt = 42L) }
        assertEquals(RatingPacing(1, 42L), rating.pacing.first())
    }
}
