package com.kvrae.beadsleads.presentation.menu

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.launch

/** The menu's panels, the settings and the stats */
class MenuViewModel(
    private val settings: SettingsRepository,
    private val stats: StatsRepository,
    games: GameRepository,
) : MviViewModel<MenuState, MenuIntent, MenuEffect>(MenuState()) {
    init {
        viewModelScope.launch { settings.settings.collect { reduce { copy(settings = it) } } }
        viewModelScope.launch { stats.stats.collect { reduce { copy(stats = it) } } }
        viewModelScope.launch { games.saved.collect { reduce { copy(unfinished = it) } } }
    }

    override fun send(intent: MenuIntent) {
        when (intent) {
            is MenuIntent.Open -> reduce { copy(panel = intent.panel) }
            is MenuIntent.ShowTab -> reduce { copy(tab = intent.tab) }
            MenuIntent.Back -> reduce { copy(panel = panel.parent) }
            is MenuIntent.Play -> emit(MenuEffect.StartGame(intent.mode, intent.level))
            MenuIntent.Learn -> emit(MenuEffect.Learn)
            MenuIntent.Continue -> now.unfinished?.let { emit(MenuEffect.ContinueGame(it)) }
            is MenuIntent.SetSound -> change { it.copy(sound = intent.on) }
            is MenuIntent.SetVibration -> change { it.copy(vibration = intent.on) }
            is MenuIntent.SetLanguage -> change { it.copy(language = intent.language) }
            is MenuIntent.SetTimer -> change { it.copy(timer = intent.seconds) }
            is MenuIntent.SetBeadColors -> change { it.copy(beadColors = intent.colors) }
            is MenuIntent.SetBackground -> change { it.copy(background = intent.background) }
            is MenuIntent.SetBoard -> change { it.copy(board = intent.board) }
            is MenuIntent.SetStarter -> change { it.copy(starter = intent.starter) }
            is MenuIntent.SetHints -> change { it.copy(hintEvery = intent.every) }
            is MenuIntent.SetUndo -> change { it.copy(undo = intent.on) }
            MenuIntent.ResetSettings -> change { Settings(language = it.language) }
            MenuIntent.ResetStats -> viewModelScope.launch { stats.update { Stats() } }
        }
    }

    /** The new settings come back through the repository, to every screen at once */
    private fun change(change: (Settings) -> Settings) {
        viewModelScope.launch { settings.update(change) }
    }
}
