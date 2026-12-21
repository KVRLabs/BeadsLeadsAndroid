package com.kvrae.beadsleads.di

import android.app.Application
import com.kvrae.beadsleads.BuildConfig
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kvrae.beadsleads.data.achievementRepository
import com.kvrae.beadsleads.data.adRepository
import com.kvrae.beadsleads.data.gameRepository
import com.kvrae.beadsleads.data.puzzleRepository
import com.kvrae.beadsleads.data.ratingRepository
import com.kvrae.beadsleads.data.settingsRepository
import com.kvrae.beadsleads.data.shopRepository
import com.kvrae.beadsleads.data.statsRepository
import com.kvrae.beadsleads.domain.ads.AdBreaks
import com.kvrae.beadsleads.domain.rating.AskForRating
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.RecordResult
import com.kvrae.beadsleads.domain.usecase.ReviewGame
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.ads.PretendAds
import com.kvrae.beadsleads.presentation.app.AppViewModel
import com.kvrae.beadsleads.presentation.game.GameViewModel
import com.kvrae.beadsleads.presentation.menu.MenuViewModel
import com.kvrae.beadsleads.presentation.puzzle.PuzzleViewModel
import com.kvrae.beadsleads.presentation.tutorial.TutorialViewModel
import java.time.LocalDate

/** Puts the layers together: the only place that knows which repositories, ads and store the app uses */
class AppContainer(context: Application) {
    private val settings = settingsRepository(context)
    private val stats = statsRepository(context)
    private val games = gameRepository(context)
    private val puzzles = puzzleRepository(context)
    private val achievements = achievementRepository(context)
    private val unlock = UnlockAchievements(stats, puzzles, achievements)
    private val today = { LocalDate.now().toEpochDay() }

    private val store = storeServices(context)

    /**
     * What a debug build's store doesn't have, it pretends to: the GitHub build's ads, and "Remove ads" until the
     * stores sell it. Where a store has ads, its debug build plays the network's test ads.
     */
    val pretend = if (BuildConfig.DEBUG && !(store.ads.offered && store.purchases.available)) PretendAds() else null
    private val ads = pretend?.takeUnless { store.ads.offered } ?: store.ads
    private val purchases = pretend?.takeUnless { store.purchases.available } ?: store.purchases
    private val adPacing = adRepository(context)
    private val shop = shopRepository(context)
    private val adBreaks = AdBreaks(ads, adPacing, System::currentTimeMillis)
    private val askForRating = AskForRating(store.rating, ratingRepository(context), stats, System::currentTimeMillis)

    val viewModels = viewModelFactory {
        initializer { AppViewModel(settings) }
        initializer { TutorialViewModel(settings) }
        initializer { MenuViewModel(settings, stats, games, puzzles, achievements, unlock, FindPuzzle(), purchases, adPacing, ads, shop, today) }
        initializer { GameViewModel(settings, stats, games, CpuPlayer(), RecordResult(stats), ReviewGame(), unlock, ads, adBreaks, askForRating) }
        initializer { PuzzleViewModel(settings, puzzles, FindPuzzle(), CpuPlayer(), unlock, today) }
    }
}
