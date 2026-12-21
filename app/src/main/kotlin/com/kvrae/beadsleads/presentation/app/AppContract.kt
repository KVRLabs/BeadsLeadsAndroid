package com.kvrae.beadsleads.presentation.app

import com.kvrae.beadsleads.domain.model.Settings

enum class Screen { Splash, Menu, Game, Tutorial, Puzzle }

data class AppState(
    val screen: Screen = Screen.Splash,
    /** For the bead palette, the system bars, the sounds and the vibration, which every screen shares */
    val settings: Settings = Settings(),
)

sealed interface AppIntent {
    /** The intro ended or was skipped */
    data object IntroDone : AppIntent
    data object ShowGame : AppIntent
    data object ShowMenu : AppIntent
    data object ShowTutorial : AppIntent
    data object ShowPuzzle : AppIntent
}
