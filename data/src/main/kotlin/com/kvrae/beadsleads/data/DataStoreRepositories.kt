package com.kvrae.beadsleads.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import com.kvrae.beadsleads.domain.model.LOOKS
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.model.key
import com.kvrae.beadsleads.domain.repository.AchievementRepository
import com.kvrae.beadsleads.domain.repository.AdRepository
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.ShopRepository
import com.kvrae.beadsleads.domain.rating.RatingPacing
import com.kvrae.beadsleads.domain.rating.RatingRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Everything shares one file. Its name and keys are on players' phones: changing one loses what they saved.

private val Context.dataStore by preferencesDataStore("beadsleads")

fun settingsRepository(context: Context): SettingsRepository = DataStoreSettingsRepository(context.applicationContext.dataStore)

fun statsRepository(context: Context): StatsRepository = DataStoreStatsRepository(context.applicationContext.dataStore)

fun gameRepository(context: Context): GameRepository = DataStoreGameRepository(context.applicationContext.dataStore)

fun puzzleRepository(context: Context): PuzzleRepository = DataStorePuzzleRepository(context.applicationContext.dataStore)

fun achievementRepository(context: Context): AchievementRepository = DataStoreAchievementRepository(context.applicationContext.dataStore)

fun adRepository(context: Context): AdRepository = DataStoreAdRepository(context.applicationContext.dataStore)

fun shopRepository(context: Context): ShopRepository = DataStoreShopRepository(context.applicationContext.dataStore)

fun ratingRepository(context: Context): RatingRepository = DataStoreRatingRepository(context.applicationContext.dataStore)

internal class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {
    private val sound = booleanPreferencesKey("sound")
    private val vibration = booleanPreferencesKey("vibration")
    private val beadColors = intPreferencesKey("bead_colors")
    private val background = intPreferencesKey("background")
    private val board = stringPreferencesKey("board")
    private val starter = stringPreferencesKey("starter")
    private val hintEvery = intPreferencesKey("hint_every")
    private val undo = booleanPreferencesKey("undo")
    private val language = stringPreferencesKey("language")
    private val timer = intPreferencesKey("turn_timer")
    private val firstTo = intPreferencesKey("first_to")
    private val nameOne = stringPreferencesKey("name_one")
    private val nameTwo = stringPreferencesKey("name_two")
    private val fairStart = booleanPreferencesKey("fair_start")
    private val marks = booleanPreferencesKey("marks")
    private val tutorialOffer = booleanPreferencesKey("tutorial_offer")

    /**
     * Version 2.0.0's key. It was off by default and saved along with any other setting, so a 0 there doesn't mean
     * the player chose it: only a time does.
     */
    private val oldTimer = intPreferencesKey("timer")

    override val settings = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences): Settings {
        val d = Settings()
        return Settings(
            sound = p[sound] ?: d.sound,
            vibration = p[vibration] ?: d.vibration,
            beadColors = BeadColors.entries.getOrNull(p[beadColors] ?: 0) ?: d.beadColors,
            background = Background.entries.getOrNull(p[background] ?: 0) ?: d.background,
            timer = p[timer] ?: p[oldTimer]?.takeIf { it > 0 } ?: d.timer,
            board = BoardStyle.entries.find { it.name == p[board] } ?: d.board,
            starter = Starter.entries.find { it.name == p[starter] } ?: d.starter,
            hintEvery = p[hintEvery] ?: d.hintEvery,
            undo = p[undo] ?: d.undo,
            language = Language.entries.find { it.name == p[language] } ?: d.language,
            firstTo = p[firstTo] ?: d.firstTo,
            nameOne = p[nameOne] ?: d.nameOne,
            nameTwo = p[nameTwo] ?: d.nameTwo,
            fairStart = p[fairStart] ?: d.fairStart,
            marks = p[marks] ?: d.marks,
            tutorialOffer = p[tutorialOffer] ?: d.tutorialOffer,
        )
    }

    override suspend fun update(change: (Settings) -> Settings) {
        store.edit { p ->
            val next = change(read(p))
            p[sound] = next.sound
            p[vibration] = next.vibration
            p[beadColors] = next.beadColors.ordinal
            p[background] = next.background.ordinal
            p[timer] = next.timer
            p[board] = next.board.name
            p[starter] = next.starter.name
            p[hintEvery] = next.hintEvery
            p[undo] = next.undo
            p[language] = next.language.name
            p[firstTo] = next.firstTo
            p[nameOne] = next.nameOne
            p[nameTwo] = next.nameTwo
            p[fairStart] = next.fairStart
            p[marks] = next.marks
            p[tutorialOffer] = next.tutorialOffer
        }
    }
}

internal class DataStoreStatsRepository(private val store: DataStore<Preferences>) : StatsRepository {
    private val played = intPreferencesKey("played")
    private val streak = intPreferencesKey("streak")
    private val bestStreak = intPreferencesKey("best_streak")
    private val matchesWon = intPreferencesKey("matches_won")
    private val arcadeWins = intPreferencesKey("arcade_wins")
    private fun wins(level: Level) = intPreferencesKey("wins_${level.name}")

    override val stats = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences) = Stats(
        played = p[played] ?: 0,
        wins = Level.entries.associateWith { p[wins(it)] ?: 0 },
        streak = p[streak] ?: 0,
        bestStreak = p[bestStreak] ?: 0,
        matchesWon = p[matchesWon] ?: 0,
        arcadeWins = p[arcadeWins] ?: 0,
    )

    override suspend fun update(change: (Stats) -> Stats) {
        store.edit { p ->
            val next = change(read(p))
            p[played] = next.played
            Level.entries.forEach { p[wins(it)] = next.wins[it] ?: 0 }
            p[streak] = next.streak
            p[bestStreak] = next.bestStreak
            p[matchesWon] = next.matchesWon
            p[arcadeWins] = next.arcadeWins
        }
    }
}

/**
 * Kept as text: mode, level, both scores, the moves, when hints and undo are back, the wins the match is played to, who
 * started, whether the center was closed to the first bead and whether it has powers, such as
 * `VsCpu|Hard|1|0|0-0 3-1|6|0|3|One|true|false`. A move with a power ends in its name: `0-8-Jump`. Version 2.0.0 stopped
 * before the last four.
 */
internal class DataStoreGameRepository(private val store: DataStore<Preferences>) : GameRepository {
    private val game = stringPreferencesKey("game")

    override val saved = store.data.map { it[game] }.distinctUntilChanged().map { it?.let(::read) }

    override suspend fun save(game: SavedGame?) {
        store.edit { p -> if (game == null) p.remove(this.game) else p[this.game] = write(game) }
    }

    private fun write(game: SavedGame) = with(game) {
        listOf(match.mode.name, match.level.name, series.one, series.two, match.history.joinToString(" ") { listOfNotNull(it.bead, it.to, it.power?.name).joinToString("-") }, hintReadyAt, undoReadyAt, series.target, match.first?.name.orEmpty(), match.fairStart, match.isArcade).joinToString("|")
    }

    /** Null for anything that isn't a legal unfinished game: there is just nothing to continue then */
    private fun read(text: String): SavedGame? = runCatching {
        val parts = text.split("|")
        val (mode, level, one, two, moves) = parts
        val history = moves.split(" ").filter(String::isNotEmpty).map { move -> move.split("-").let { Move(it[0].toInt(), it[1].toInt(), it.getOrNull(2)?.let(Power::valueOf)) } }
        fun number(i: Int) = parts.getOrNull(i)?.toInt() ?: 0
        val first = Player.entries.find { it.name == parts.getOrNull(8) }
        val match = Mode.entries.first { it.name == mode }.let { m ->
            val l = Level.entries.first { it.name == level }
            Match.replay(m, l, history, first ?: Match.firstIn(m, history), fairStart = parts.getOrNull(9).toBoolean(), arcade = parts.getOrNull(10).toBoolean())
        }
        SavedGame(match, Series(one.toInt(), two.toInt(), number(7)), number(5), number(6)).takeIf { it.isWorthKeeping }
    }.getOrNull()
}

internal class DataStorePuzzleRepository(private val store: DataStore<Preferences>) : PuzzleRepository {
    private val solved = intPreferencesKey("puzzles_solved")
    private val perfect = intPreferencesKey("puzzles_perfect")
    private val lastDay = longPreferencesKey("puzzle_last_day")
    private val streak = intPreferencesKey("puzzle_streak")
    private val bestStreak = intPreferencesKey("puzzle_best_streak")

    override val progress = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences) = PuzzleProgress(p[solved] ?: 0, p[perfect] ?: 0, p[lastDay], p[streak] ?: 0, p[bestStreak] ?: 0)

    override suspend fun update(change: (PuzzleProgress) -> PuzzleProgress) {
        store.edit { p ->
            val next = change(read(p))
            val day = next.lastDay ?: return@edit
            p[solved] = next.solved
            p[perfect] = next.perfect
            p[lastDay] = day
            p[streak] = next.streakOn(day)
            p[bestStreak] = next.bestStreak
        }
    }

    private val collectionSolved = stringSetPreferencesKey("collection_solved")
    private val collectionPerfect = stringSetPreferencesKey("collection_perfect")

    override val collection = store.data.map { PuzzleCollection(numbers(it[collectionSolved]), numbers(it[collectionPerfect])) }.distinctUntilChanged()

    private fun numbers(saved: Set<String>?) = saved.orEmpty().mapNotNull(String::toIntOrNull).toSet()

    override suspend fun solve(number: Int, perfect: Boolean) {
        store.edit { p ->
            p[collectionSolved] = p[collectionSolved].orEmpty() + "$number"
            if (perfect) p[collectionPerfect] = p[collectionPerfect].orEmpty() + "$number"
        }
    }
}

internal class DataStoreAchievementRepository(private val store: DataStore<Preferences>) : AchievementRepository {
    private val names = stringSetPreferencesKey("achievements")

    override val unlocked = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences) = p[names].orEmpty().let { names -> Achievement.entries.filter { it.name in names }.toSet() }

    override suspend fun add(achievements: List<Achievement>): List<Achievement> {
        var new = emptyList<Achievement>()
        store.edit { p ->
            new = achievements - read(p)
            if (new.isNotEmpty()) p[names] = p[names].orEmpty() + new.map { it.name }
        }
        return new
    }
}

internal class DataStoreAdRepository(private val store: DataStore<Preferences>) : AdRepository {
    private val adFree = booleanPreferencesKey("ad_free")
    private val gamesSince = intPreferencesKey("games_since_ad")
    private val lastAt = longPreferencesKey("last_ad_at")

    override val pacing = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences) = AdPacing(p[adFree] ?: false, p[gamesSince] ?: 0, p[lastAt] ?: 0)

    override suspend fun update(change: (AdPacing) -> AdPacing) {
        store.edit { p ->
            val next = change(read(p))
            p[adFree] = next.adFree
            p[gamesSince] = next.gamesSince
            p[lastAt] = next.lastAt
        }
    }
}

/** Each look's ads, such as `BoardStyle.Neon=2`, under its [key] */
internal class DataStoreShopRepository(private val store: DataStore<Preferences>) : ShopRepository {
    private val watchedKey = stringSetPreferencesKey("looks_watched")

    override val watched = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences): Map<Look, Int> = p[watchedKey].orEmpty().mapNotNull { entry ->
        val (key, count) = entry.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null
        val look = LOOKS.find { it.key == key } ?: return@mapNotNull null
        count.toIntOrNull()?.let { look to it }
    }.toMap()

    override suspend fun addWatched(look: Look): Int = change(look) { it + 1 }

    override suspend fun atLeast(look: Look, count: Int) {
        change(look) { maxOf(it, count) }
    }

    private suspend fun change(look: Look, change: (Int) -> Int): Int {
        var now = 0
        store.edit { p ->
            val counts = read(p).toMutableMap()
            now = change(counts[look] ?: 0)
            counts[look] = now
            p[watchedKey] = counts.map { (l, n) -> "${l.key}=$n" }.toSet()
        }
        return now
    }
}

internal class DataStoreRatingRepository(private val store: DataStore<Preferences>) : RatingRepository {
    private val asked = intPreferencesKey("rating_asked")
    private val lastAt = longPreferencesKey("rating_last_at")

    override val pacing = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences) = RatingPacing(p[asked] ?: 0, p[lastAt] ?: 0L)

    override suspend fun update(change: (RatingPacing) -> RatingPacing) {
        store.edit { p ->
            val next = change(read(p))
            p[asked] = next.asked
            p[lastAt] = next.lastAt
        }
    }
}
