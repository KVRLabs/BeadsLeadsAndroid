package com.kvrae.beadsleads.domain.repository

import com.kvrae.beadsleads.domain.ads.AdPacing
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import kotlinx.coroutines.flow.Flow

// What stays on the device between launches. Updates are atomic, so two quick changes both count.

interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun update(change: (Settings) -> Settings)
}

interface StatsRepository {
    val stats: Flow<Stats>
    suspend fun update(change: (Stats) -> Stats)
}

interface GameRepository {
    /** The game to continue, if one was left unfinished */
    val saved: Flow<SavedGame?>
    suspend fun save(game: SavedGame?)
}

interface PuzzleRepository {
    val progress: Flow<PuzzleProgress>
    suspend fun update(change: (PuzzleProgress) -> PuzzleProgress)

    val collection: Flow<PuzzleCollection>

    /** Adds a puzzle of the collection. Once [perfect], it stays so. */
    suspend fun solve(number: Int, perfect: Boolean)
}

interface AdRepository {
    val pacing: Flow<AdPacing>
    suspend fun update(change: (AdPacing) -> AdPacing)
}

interface ShopRepository {
    /** The ads watched for each look that has a price */
    val watched: Flow<Map<Look, Int>>

    /** One more ad for [look]. Returns the count now. */
    suspend fun addWatched(look: Look): Int

    /** At least [count] for [look]: unlocked without ads, by a challenge */
    suspend fun atLeast(look: Look, count: Int)
}

interface AchievementRepository {
    val unlocked: Flow<Set<Achievement>>

    /** Returns those that weren't there yet */
    suspend fun add(achievements: List<Achievement>): List<Achievement>
}
