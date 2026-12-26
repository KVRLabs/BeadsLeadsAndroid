package com.kvrae.beadsleads.presentation.menu

import androidx.lifecycle.viewModelScope
import com.kvrae.beadsleads.domain.ads.Ads
import com.kvrae.beadsleads.domain.ads.Buying
import com.kvrae.beadsleads.domain.ads.Purchases
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Challenge
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.adPrice
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.AchievementRepository
import com.kvrae.beadsleads.domain.repository.AdRepository
import com.kvrae.beadsleads.domain.repository.GameRepository
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.SettingsRepository
import com.kvrae.beadsleads.domain.repository.ShopRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.combine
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
    private val purchases: Purchases,
    private val ads: AdRepository,
    private val rewards: Ads,
    private val shop: ShopRepository,
    private val today: () -> Long,
) : MviViewModel<MenuState, MenuIntent, MenuEffect>(MenuState(sellsAdRemoval = purchases.available, adsOffered = rewards.offered)) {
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
        viewModelScope.launch { ads.pacing.collect { reduce { copy(adFree = it.adFree) } } }
        viewModelScope.launch { shop.watched.collect { reduce { copy(watched = it) } } }
        viewModelScope.launch { rewards.canReward.collect { reduce { copy(adsReady = it) } } }
        viewModelScope.launch { rewards.privacyOptions.collect { reduce { copy(adPrivacy = it) } } }
        // Without ads, challenges unlock the exclusive looks. Kept once reached, even if the stats are cleared.
        if (!rewards.offered) viewModelScope.launch {
            combine(stats.stats, puzzles.progress, ::Pair).collect { (stats, progress) ->
                Challenge.entries.filter { it.isReached(stats, progress) }.forEach { shop.atLeast(it.look, it.unlocks) }
            }
        }
        // Bought before this install, or on another phone: the store remembers
        if (purchases.available) viewModelScope.launch { if (purchases.owned()) setAdFree() }
    }

    override fun send(intent: MenuIntent) {
        when (intent) {
            // A game mode picked on the main menu: the tutorial first, while it's suggested
            is MenuIntent.Open -> if (intent.panel in MODES && now.panel == MenuPanel.Main && now.settings.tutorialOffer) reduce { copy(offer = intent) } else open(intent.panel)
            MenuIntent.Refresh -> reduce { copy(puzzleSolved = puzzles.lastDay == today()) }
            is MenuIntent.ShowTab -> reduce { copy(tab = intent.tab) }
            MenuIntent.Back -> reduce { show(parent) }
            is MenuIntent.Play -> emit(MenuEffect.StartGame(intent.mode, intent.level, now.settings.firstTo, now.arcade))
            is MenuIntent.PlayTogether -> {
                change { it.copy(nameOne = tidy(intent.one), nameTwo = tidy(intent.two)) }
                emit(MenuEffect.StartGame(Mode.VsPlayer, Level.Normal, now.settings.firstTo, now.arcade))
            }
            MenuIntent.SkipTutorial -> {
                val asked = now.offer
                reduce { copy(offer = null) }
                change { it.copy(tutorialOffer = false) }
                if (asked is MenuIntent.Open) open(asked.panel)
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
            is MenuIntent.WatchFor -> watchFor(intent.look)
            is MenuIntent.Use -> when (val look = intent.look) {
                is BeadColors -> send(MenuIntent.SetBeadColors(look))
                is BoardStyle -> send(MenuIntent.SetBoard(look))
                is Background -> send(MenuIntent.SetBackground(look))
            }
            MenuIntent.AdPrivacy -> viewModelScope.launch { rewards.showPrivacyOptions() }
            MenuIntent.RemoveAds -> ask {
                when (purchases.removeAds()) {
                    Buying.Paid -> null
                    Buying.Pending -> PurchaseNote.Pending
                    Buying.No -> PurchaseNote.Failed
                }
            }
            MenuIntent.RestorePurchase -> ask { PurchaseNote.NothingToRestore.takeUnless { purchases.owned() } }
        }
    }

    /** One ad more towards a look; it's unlocked once there have been as many as its price */
    private fun watchFor(look: Look) {
        val price = look.adPrice ?: return
        if (now.watchingFor != null || now.canUse(look) || !rewards.offered) return
        if (!now.adsReady) return reduce { copy(shopNote = ShopNote(look, ShopNote.Kind.NoAd)) }
        reduce { copy(watchingFor = look, shopNote = null) }
        viewModelScope.launch {
            val kind = if (rewards.reward()) ShopNote.Kind.Unlocked.takeIf { shop.addWatched(look) >= price } else ShopNote.Kind.Missed
            reduce { copy(watchingFor = null, shopNote = kind?.let { ShopNote(look, it) }) }
        }
    }

    /** The store's answer: ads gone if [store] has nothing to say, or its note */
    private fun ask(store: suspend () -> PurchaseNote?) {
        if (!purchases.available || now.adFree || now.buying) return
        reduce { copy(buying = true, purchaseNote = null) }
        viewModelScope.launch {
            val note = store()
            if (note == null) setAdFree()
            reduce { copy(buying = false, purchaseNote = note) }
        }
    }

    private suspend fun setAdFree() = ads.update { it.copy(adFree = true) }

    private fun open(panel: MenuPanel) = reduce { show(panel).copy(puzzleSolved = puzzles.lastDay == today(), shopNote = null) }

    private companion object {
        val MODES = setOf(MenuPanel.Modes, MenuPanel.Arcade)
    }

    private fun tidy(name: String) = name.take(Settings.NAME_LENGTH).trim()

    /** The new settings come back through the repository, to every screen at once */
    private fun change(change: (Settings) -> Settings) {
        viewModelScope.launch { settings.update(change) }
    }
}
