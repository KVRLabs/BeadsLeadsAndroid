package com.kvrae.beadsleads.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Everything shares one file. Its name and keys are on players' phones: changing one loses what they saved.

private val Context.dataStore by preferencesDataStore("beadsleads")

fun settingsRepository(context: Context): SettingsRepository = DataStoreSettingsRepository(context.applicationContext.dataStore)

fun statsRepository(context: Context): StatsRepository = DataStoreStatsRepository(context.applicationContext.dataStore)

fun gameRepository(context: Context): GameRepository = DataStoreGameRepository(context.applicationContext.dataStore)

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
        }
    }
}

internal class DataStoreStatsRepository(private val store: DataStore<Preferences>) : StatsRepository {
    private val played = intPreferencesKey("played")
    private val streak = intPreferencesKey("streak")
    private val bestStreak = intPreferencesKey("best_streak")
    private fun wins(level: Level) = intPreferencesKey("wins_${level.name}")

    override val stats = store.data.map(::read).distinctUntilChanged()

    private fun read(p: Preferences) = Stats(
        played = p[played] ?: 0,
        wins = Level.entries.associateWith { p[wins(it)] ?: 0 },
        streak = p[streak] ?: 0,
        bestStreak = p[bestStreak] ?: 0,
    )

    override suspend fun update(change: (Stats) -> Stats) {
        store.edit { p ->
            val next = change(read(p))
            p[played] = next.played
            Level.entries.forEach { p[wins(it)] = next.wins[it] ?: 0 }
            p[streak] = next.streak
            p[bestStreak] = next.bestStreak
        }
    }
}

/** Kept as text: mode, level, both scores, the moves and when hints are back, such as `VsCpu|Hard|1|0|0-4 3-1|6` */
internal class DataStoreGameRepository(private val store: DataStore<Preferences>) : GameRepository {
    private val game = stringPreferencesKey("game")

    override val saved = store.data.map { it[game] }.distinctUntilChanged().map { it?.let(::read) }

    override suspend fun save(game: SavedGame?) {
        store.edit { p -> if (game == null) p.remove(this.game) else p[this.game] = write(game) }
    }

    private fun write(game: SavedGame) = with(game) {
        listOf(match.mode.name, match.level.name, series.one, series.two, match.history.joinToString(" ") { "${it.bead}-${it.to}" }, hintReadyAt, undoReadyAt).joinToString("|")
    }

    /** Null for anything that isn't a legal unfinished game: there is just nothing to continue then */
    private fun read(text: String): SavedGame? = runCatching {
        val parts = text.split("|")
        val (mode, level, one, two, moves) = parts
        val history = moves.split(" ").map { move -> move.split("-").let { (bead, to) -> Move(bead.toInt(), to.toInt()) } }
        val match = Match.replay(Mode.entries.first { it.name == mode }, Level.entries.first { it.name == level }, history)
        SavedGame(match, Series(one.toInt(), two.toInt()), parts.getOrNull(5)?.toInt() ?: 0, parts.getOrNull(6)?.toInt() ?: 0).takeUnless { match.isOver }
    }.getOrNull()
}
