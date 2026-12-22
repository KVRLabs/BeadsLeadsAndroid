package com.kvrae.beadsleads.presentation

import com.kvrae.beadsleads.domain.ads.AdPacing
import com.kvrae.beadsleads.domain.ads.Ads
import com.kvrae.beadsleads.domain.ads.Buying
import com.kvrae.beadsleads.domain.ads.Purchases
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.rating.Rating
import com.kvrae.beadsleads.domain.rating.RatingPacing
import com.kvrae.beadsleads.domain.rating.RatingRepository
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.AchievementRepository
import com.kvrae.beadsleads.domain.repository.AdRepository
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.ShopRepository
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

class FakeAdPacing(pacing: AdPacing = AdPacing()) : AdRepository {
    override val pacing = MutableStateFlow(pacing)
    override suspend fun update(change: (AdPacing) -> AdPacing) = pacing.update(change)
}

/** Ads that answer at once: [earns] says whether a rewarded one is watched to the end */
class FakeAds(ready: Boolean = true, var earns: Boolean = true, override val offered: Boolean = true) : Ads {
    override val canReward = MutableStateFlow(ready)
    var rewarded = 0
    var between = 0
    override suspend fun reward(): Boolean {
        rewarded++
        return earns
    }
    override suspend fun interstitial() {
        between++
    }
    override val privacyOptions = MutableStateFlow(false)
    var privacyShown = 0
    override suspend fun showPrivacyOptions() {
        privacyShown++
    }
}

class FakeRating : Rating {
    var asked = 0
    override suspend fun ask() {
        asked++
    }
}

class FakeRatingPacing : RatingRepository {
    override val pacing = MutableStateFlow(RatingPacing())
    override suspend fun update(change: (RatingPacing) -> RatingPacing) = pacing.update(change)
}

class FakeShop : ShopRepository {
    override val watched = MutableStateFlow<Map<Look, Int>>(emptyMap())
    override suspend fun addWatched(look: Look): Int {
        watched.update { it + (look to (it[look] ?: 0) + 1) }
        return watched.value.getValue(look)
    }
    override suspend fun atLeast(look: Look, count: Int) = watched.update { it + (look to maxOf(it[look] ?: 0, count)) }
}

class FakePurchases(override val available: Boolean = true, var answer: Buying = Buying.Paid, var owns: Boolean = false) : Purchases {
    override suspend fun removeAds() = answer.also { if (it == Buying.Paid) owns = true }
    override suspend fun owned() = owns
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
