package com.kvrae.beadsleads.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kvrae.beadsleads.game.Level
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class BeadColors { Classic, Lemon }
enum class Background { Sand, Garden }

data class Settings(
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val beadColors: BeadColors = BeadColors.Classic,
    val background: Background = Background.Sand,
    /** Seconds per move; 0 is off */
    val timer: Int = 0,
) {
    companion object {
        val TIMERS = listOf(0, 10, 20)
    }
}

/** Games against the CPU. Two-player games aren't counted: both players share the phone. */
data class Stats(
    val played: Int = 0,
    val wins: Map<Level, Int> = emptyMap(),
    val streak: Int = 0,
    val bestStreak: Int = 0,
) {
    val won get() = wins.values.sum()

    /** [won] is null for a draw, which keeps the streak */
    fun plus(level: Level, won: Boolean?): Stats {
        val streak = when (won) {
            true -> streak + 1
            false -> 0
            null -> streak
        }
        return Stats(
            played = played + 1,
            wins = if (won == true) wins + (level to (wins[level] ?: 0) + 1) else wins,
            streak = streak,
            bestStreak = maxOf(bestStreak, streak),
        )
    }
}

data class Saved(val settings: Settings = Settings(), val stats: Stats = Stats())

/** What stays on the device between launches */
interface GameStore {
    val saved: Flow<Saved>
    suspend fun update(change: (Saved) -> Saved)
}

private val Context.dataStore by preferencesDataStore("beadsleads")

class DataStoreGameStore(private val context: Context) : GameStore {
    private val sound = booleanPreferencesKey("sound")
    private val vibration = booleanPreferencesKey("vibration")
    private val beadColors = intPreferencesKey("bead_colors")
    private val background = intPreferencesKey("background")
    private val timer = intPreferencesKey("timer")
    private val played = intPreferencesKey("played")
    private val streak = intPreferencesKey("streak")
    private val bestStreak = intPreferencesKey("best_streak")
    private fun wins(level: Level) = intPreferencesKey("wins_${level.name}")

    override val saved = context.dataStore.data.map(::read)

    private fun read(p: Preferences): Saved {
        val d = Settings()
        return Saved(
            Settings(
                sound = p[sound] ?: d.sound,
                vibration = p[vibration] ?: d.vibration,
                beadColors = BeadColors.entries.getOrNull(p[beadColors] ?: 0) ?: d.beadColors,
                background = Background.entries.getOrNull(p[background] ?: 0) ?: d.background,
                timer = p[timer] ?: d.timer,
            ),
            Stats(
                played = p[played] ?: 0,
                wins = Level.entries.associateWith { p[wins(it)] ?: 0 },
                streak = p[streak] ?: 0,
                bestStreak = p[bestStreak] ?: 0,
            ),
        )
    }

    override suspend fun update(change: (Saved) -> Saved) {
        // Read and written in one transaction, so two quick changes both count
        context.dataStore.edit { p ->
            val next = change(read(p))
            p[sound] = next.settings.sound
            p[vibration] = next.settings.vibration
            p[beadColors] = next.settings.beadColors.ordinal
            p[background] = next.settings.background.ordinal
            p[timer] = next.settings.timer
            p[played] = next.stats.played
            Level.entries.forEach { p[wins(it)] = next.stats.wins[it] ?: 0 }
            p[streak] = next.stats.streak
            p[bestStreak] = next.stats.bestStreak
        }
    }
}
