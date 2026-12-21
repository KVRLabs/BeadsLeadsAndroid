package com.kvrae.beadsleads.presentation.menu

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.AchievementRepository
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.launch

/** The menu's panels, the settings and the stats */
class MenuViewModel(
    private val settings: SettingsRepository,
    private val stats: StatsRepository,
    games: GameRepository,
    puzzles: PuzzleRepository,
    achievements: AchievementRepository,
    unlock: UnlockAchievements,
    findPuzzle: FindPuzzle,
    private val today: () -> Long,
) : MviViewModel<MenuState, MenuIntent, MenuEffect>(MenuState()) {
    init {
        viewModelScope.launch { settings.settings.collect { reduce { copy(settings = it) } } }
        viewModelScope.launch { stats.stats.collect { reduce { copy(stats = it) } } }
        viewModelScope.launch { games.saved.collect { reduce { copy(unfinished = it) } } }
        viewModelScope.launch { puzzles.progress.collect { reduce { copy(puzzles = it, puzzleSolved = it.lastDay == today()) } } }
        viewModelScope.launch { puzzles.collection.collect { reduce { copy(collection = it) } } }
        viewModelScope.launch { findPuzzle.collection().let { all -> reduce { copy(puzzleMoves = all.map { it.moves }) } } }
        viewModelScope.launch { achievements.unlocked.collect { reduce { copy(unlocked = it) } } }
        // For games won before there were achievements
        viewModelScope.launch { unlock() }
    }

    override fun send(intent: MenuIntent) {
        when (intent) {
            is MenuIntent.Open -> reduce { show(intent.panel).copy(puzzleSolved = puzzles.lastDay == today()) }
            MenuIntent.Refresh -> reduce { copy(puzzleSolved = puzzles.lastDay == today()) }
            is MenuIntent.ShowTab -> reduce { copy(tab = intent.tab) }
            MenuIntent.Back -> reduce { show(parent) }
            is MenuIntent.Play -> play(intent)
            is MenuIntent.PlayTogether -> {
                change { it.copy(nameOne = tidy(intent.one), nameTwo = tidy(intent.two)) }
                play(intent)
            }
            MenuIntent.SkipTutorial -> {
                val asked = now.offer
                reduce { copy(offer = null) }
                change { it.copy(tutorialOffer = false) }
                if (asked != null) start(asked)
            }
            MenuIntent.CloseOffer -> reduce { copy(offer = null) }
            is MenuIntent.SolvePuzzle -> emit(MenuEffect.SolvePuzzle(intent.number))
            is MenuIntent.SetFirstTo -> change { it.copy(firstTo = intent.wins) }
            // Seen once, it needn't be suggested again
            MenuIntent.Learn -> {
                reduce { copy(offer = null) }
                change { it.copy(tutorialOffer = false) }
                emit(MenuEffect.Learn)
            }
            MenuIntent.Continue -> now.unfinished?.let { emit(MenuEffect.ContinueGame(it)) }
            is MenuIntent.SetSound -> change { it.copy(sound = intent.on) }
            is MenuIntent.SetVibration -> change { it.copy(vibration = intent.on) }
            is MenuIntent.SetLanguage -> change { it.copy(language = intent.language) }
            is MenuIntent.SetTimer -> change { it.copy(timer = intent.seconds) }
            is MenuIntent.SetBeadColors -> if (now.canUse(intent.colors)) change { it.copy(beadColors = intent.colors) }
            is MenuIntent.SetBackground -> if (now.canUse(intent.background)) change { it.copy(background = intent.background) }
            is MenuIntent.SetBoard -> if (now.canUse(intent.board)) change { it.copy(board = intent.board) }
            is MenuIntent.SetStarter -> change { it.copy(starter = intent.starter) }
            is MenuIntent.SetHints -> change { it.copy(hintEvery = intent.every) }
            is MenuIntent.SetFairStart -> change { it.copy(fairStart = intent.on) }
            is MenuIntent.SetMarks -> change { it.copy(marks = intent.on) }
            is MenuIntent.SetUndo -> change { it.copy(undo = intent.on) }
            is MenuIntent.SetTutorialOffer -> change { it.copy(tutorialOffer = intent.on) }
            MenuIntent.ResetSettings -> change { Settings(language = it.language, nameOne = it.nameOne, nameTwo = it.nameTwo) }
            MenuIntent.ResetStats -> viewModelScope.launch { stats.update { Stats() } }
        }
    }

    /** The game asked for, or first the tutorial suggested */
    private fun play(intent: MenuIntent) {
        if (now.settings.tutorialOffer) reduce { copy(offer = intent) } else start(intent)
    }

    private fun start(intent: MenuIntent) {
        when (intent) {
            is MenuIntent.Play -> emit(MenuEffect.StartGame(intent.mode, intent.level, now.settings.firstTo, now.arcade))
            is MenuIntent.PlayTogether -> emit(MenuEffect.StartGame(Mode.VsPlayer, Level.Normal, now.settings.firstTo, now.arcade))
            else -> Unit
        }
    }

    private fun tidy(name: String) = name.take(Settings.NAME_LENGTH).trim()

    /** The new settings come back through the repository, to every screen at once */
    private fun change(change: (Settings) -> Settings) {
        viewModelScope.launch { settings.update(change) }
    }
}
