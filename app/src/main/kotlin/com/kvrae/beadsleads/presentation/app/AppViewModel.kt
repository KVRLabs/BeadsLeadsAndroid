package com.kvrae.beadsleads.presentation.app

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.launch

/** Which screen is up. Has no effects. */
class AppViewModel(settings: SettingsRepository) : MviViewModel<AppState, AppIntent, Nothing>(AppState()) {
    init {
        viewModelScope.launch { settings.settings.collect { reduce { copy(settings = it) } } }
    }

    override fun send(intent: AppIntent) = when (intent) {
        // A tap on Skip as the intro ends sends it twice
        AppIntent.IntroDone -> reduce { if (screen == Screen.Splash) copy(screen = Screen.Menu) else this }
        AppIntent.ShowGame -> reduce { copy(screen = Screen.Game) }
        AppIntent.ShowTutorial -> reduce { copy(screen = Screen.Tutorial) }
        AppIntent.ShowPuzzle -> reduce { copy(screen = Screen.Puzzle) }
        AppIntent.ShowMenu -> reduce { copy(screen = Screen.Menu) }
    }
}
