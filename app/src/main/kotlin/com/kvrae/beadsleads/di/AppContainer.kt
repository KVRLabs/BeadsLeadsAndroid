package com.kvrae.beadsleads.di

import android.content.Context
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kvrae.beadsleads.data.gameRepository
import com.kvrae.beadsleads.data.settingsRepository
import com.kvrae.beadsleads.data.statsRepository
import com.kvrae.beadsleads.domain.usecase.CpuPlayer
import com.kvrae.beadsleads.domain.usecase.RecordResult
import com.kvrae.beadsleads.domain.usecase.ReviewGame
import com.kvrae.beadsleads.presentation.app.AppViewModel
import com.kvrae.beadsleads.presentation.game.GameViewModel
import com.kvrae.beadsleads.presentation.menu.MenuViewModel
import com.kvrae.beadsleads.presentation.tutorial.TutorialViewModel

/** Puts the layers together: the only place that knows which repositories the app uses */
class AppContainer(context: Context) {
    private val settings = settingsRepository(context)
    private val stats = statsRepository(context)
    private val games = gameRepository(context)

    val viewModels = viewModelFactory {
        initializer { AppViewModel(settings) }
        initializer { TutorialViewModel(settings) }
        initializer { MenuViewModel(settings, stats, games) }
        initializer { GameViewModel(settings, stats, games, CpuPlayer(), RecordResult(stats), ReviewGame()) }
    }
}
