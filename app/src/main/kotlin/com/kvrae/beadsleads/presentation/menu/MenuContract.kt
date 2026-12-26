package com.kvrae.beadsleads.presentation.menu

import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.PuzzleCollection
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.model.isUnlocked

enum class MenuPanel { Main, Modes, Arcade, Level, Players, Puzzles, Settings, Stats, Achievements, Shop }
enum class SettingsTab { General, Game, Look }

data class MenuState(
    val panel: MenuPanel = MenuPanel.Main,
    /** The game being set up has powers */
    val arcade: Boolean = false,
    val tab: SettingsTab = SettingsTab.General,
    val settings: Settings = Settings(),
    val stats: Stats = Stats(),
    /** The game to continue, if one was left unfinished */
    val unfinished: SavedGame? = null,
    val puzzles: PuzzleProgress = PuzzleProgress(),
    /** Today's puzzle is done */
    val puzzleSolved: Boolean = false,
    /** The moves each puzzle of the collection takes, empty until they have been found */
    val puzzleMoves: List<Int> = emptyList(),
    val collection: PuzzleCollection = PuzzleCollection(),
    val unlocked: Set<Achievement> = emptySet(),
    /** The game mode picked while the tutorial is suggested first */
    val offer: MenuIntent? = null,
    /** This store's build sells "Remove ads" */
    val sellsAdRemoval: Boolean = false,
    val adFree: Boolean = false,
    /** Asking the store, so its buttons wait */
    val buying: Boolean = false,
    /** How the last purchase or restore went */
    val purchaseNote: PurchaseNote? = null,
    /** The ads watched for each look in the shop */
    val watched: Map<Look, Int> = emptyMap(),
    /** This build has ads at all */
    val adsOffered: Boolean = false,
    /** A rewarded ad has loaded */
    val adsReady: Boolean = false,
    /** The look an ad is playing for */
    val watchingFor: Look? = null,
    val shopNote: ShopNote? = null,
    /** The ad network asks for a way to change the ad privacy choices */
    val adPrivacy: Boolean = false,
) {
    /** Where Back goes */
    val parent get() = when (panel) {
        MenuPanel.Level, MenuPanel.Players -> if (arcade) MenuPanel.Arcade else MenuPanel.Modes
        else -> MenuPanel.Main
    }

    fun show(panel: MenuPanel) = copy(
        panel = panel,
        arcade = panel == MenuPanel.Arcade || arcade && (panel == MenuPanel.Level || panel == MenuPanel.Players),
    )

    fun canUse(look: Look) = look.isUnlocked(unlocked, watched)

    fun inUse(look: Look) = look == settings.beadColors || look == settings.board || look == settings.background
}

enum class PurchaseNote { Failed, Pending, NothingToRestore }

/** What came of the last ad for [look] */
data class ShopNote(val look: Look, val kind: Kind) {
    enum class Kind { Unlocked, Missed, NoAd }
}

sealed interface MenuIntent {
    data class Open(val panel: MenuPanel) : MenuIntent
    data object Back : MenuIntent
    /** The app is back on screen, maybe on another day */
    data object Refresh : MenuIntent
    data class ShowTab(val tab: SettingsTab) : MenuIntent
    data class Play(val mode: Mode, val level: Level = Level.Normal) : MenuIntent
    /** A two-player game, with what they call themselves */
    data class PlayTogether(val one: String, val two: String) : MenuIntent
    data object Continue : MenuIntent

    /** One of the collection, or today's without a [number] */
    data class SolvePuzzle(val number: Int? = null) : MenuIntent
    data object Learn : MenuIntent
    /** Go on to the game mode picked, and don't suggest the tutorial again */
    data object SkipTutorial : MenuIntent
    /** Neither: back to the panel */
    data object CloseOffer : MenuIntent
    data class SetSound(val on: Boolean) : MenuIntent
    data class SetVibration(val on: Boolean) : MenuIntent
    data class SetLanguage(val language: Language) : MenuIntent
    data class SetTimer(val seconds: Int) : MenuIntent
    data class SetFirstTo(val wins: Int) : MenuIntent
    data class SetBeadColors(val colors: BeadColors) : MenuIntent
    data class SetBackground(val background: Background) : MenuIntent
    data class SetBoard(val board: BoardStyle) : MenuIntent
    data class SetStarter(val starter: Starter) : MenuIntent
    data class SetHints(val every: Int) : MenuIntent
    data class SetFairStart(val on: Boolean) : MenuIntent
    data class SetMarks(val on: Boolean) : MenuIntent
    data class SetUndo(val on: Boolean) : MenuIntent
    data class SetTutorialOffer(val on: Boolean) : MenuIntent

    /** An ad towards [look] */
    data class WatchFor(val look: Look) : MenuIntent
    /** An unlocked look, from the shop */
    data class Use(val look: Look) : MenuIntent

    /** The ad network's form for the ad privacy choices */
    data object AdPrivacy : MenuIntent
    data object RemoveAds : MenuIntent
    data object RestorePurchase : MenuIntent

    /** Everything but the language and the players' names */
    data object ResetSettings : MenuIntent
    data object ResetStats : MenuIntent
}

sealed interface MenuEffect {
    data class StartGame(val mode: Mode, val level: Level, val firstTo: Int = 0, val arcade: Boolean = false) : MenuEffect
    data object Learn : MenuEffect
    data class SolvePuzzle(val number: Int?) : MenuEffect
    data class ContinueGame(val game: SavedGame) : MenuEffect
}
