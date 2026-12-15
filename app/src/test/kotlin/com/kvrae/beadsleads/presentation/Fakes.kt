package com.kvrae.beadsleads.presentation

import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.GameRepository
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

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    val dispatcher = StandardTestDispatcher()
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
