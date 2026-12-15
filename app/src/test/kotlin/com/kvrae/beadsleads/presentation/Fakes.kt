package com.kvrae.beadsleads.presentation

import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.AchievementRepository
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

class FakeSettings(settings: Settings = Settings()) : SettingsRepository {
    override val settings = MutableStateFlow(settings)
    override suspend fun update(change: (Settings) -> Settings) = settings.update(change)
}

class FakeStats(stats: Stats = Stats()) : StatsRepository {
    override val stats = MutableStateFlow(stats)
    override suspend fun update(change: (Stats) -> Stats) = stats.update(change)
}

class FakeGames(game: SavedGame? = null) : GameRepository {
    override val saved = MutableStateFlow(game)
    override suspend fun save(game: SavedGame?) {
        saved.value = game
    }
}

class FakePuzzles(progress: PuzzleProgress = PuzzleProgress()) : PuzzleRepository {
    override val progress = MutableStateFlow(progress)
    override suspend fun update(change: (PuzzleProgress) -> PuzzleProgress) = progress.update(change)

    override val collection = MutableStateFlow(PuzzleCollection())
    override suspend fun solve(number: Int, perfect: Boolean) = collection.update {
        PuzzleCollection(it.solved + number, if (perfect) it.perfect + number else it.perfect)
    }
}

class FakeAchievements : AchievementRepository {
    override val unlocked = MutableStateFlow(emptySet<Achievement>())
    override suspend fun add(achievements: List<Achievement>): List<Achievement> {
        val new = achievements - unlocked.value
        unlocked.value += new
        return new
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    val dispatcher = StandardTestDispatcher()
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
