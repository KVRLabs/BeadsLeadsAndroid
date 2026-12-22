package com.kvrae.beadsleads.presentation.menu

import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import org.junit.Assert.assertNull
import com.kvrae.beadsleads.presentation.FakeShop
import com.kvrae.beadsleads.presentation.FakeAds
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.PuzzleProgress
import com.kvrae.beadsleads.domain.model.SavedGame
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.usecase.FindPuzzle
import com.kvrae.beadsleads.domain.usecase.UnlockAchievements
import com.kvrae.beadsleads.presentation.FakeAchievements
import com.kvrae.beadsleads.presentation.FakeAdPacing
import com.kvrae.beadsleads.domain.ads.Buying
import com.kvrae.beadsleads.presentation.FakePurchases
import com.kvrae.beadsleads.presentation.FakeGames
import com.kvrae.beadsleads.presentation.FakePuzzles
import com.kvrae.beadsleads.presentation.FakeSettings
import com.kvrae.beadsleads.presentation.FakeStats
import com.kvrae.beadsleads.presentation.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MenuViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val settings = FakeSettings()
    private val stats = FakeStats(Stats(played = 3))
    private val games = FakeGames()
    private val puzzles = FakePuzzles(PuzzleProgress(lastDay = 100))
    private val achievements = FakeAchievements()
    private var day = 100L
    private val purchases = FakePurchases()
    private val adPacing = FakeAdPacing()
    private val ads = FakeAds()
    private val shop = FakeShop()
    private val vm by lazy { MenuViewModel(settings, stats, games, puzzles, achievements, UnlockAchievements(stats, puzzles, achievements), FindPuzzle(main.dispatcher), purchases, adPacing, ads, shop) { day } }

    @Test
    fun `back goes from the levels to the modes to the menu`() {
        vm.send(MenuIntent.Open(MenuPanel.Level))
        vm.send(MenuIntent.Back)
        assertEquals(MenuPanel.Modes, vm.state.value.panel)
        vm.send(MenuIntent.Back)
        assertEquals(MenuPanel.Main, vm.state.value.panel)
    }

    @Test
    fun `a locked look can't be picked until it is unlocked`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.SetBoard(BoardStyle.Rose))
        runCurrent()
        assertEquals(BoardStyle.Honey, settings.settings.value.board)
        achievements.add(listOf(Achievement.FirstWin))
        runCurrent()
        vm.send(MenuIntent.SetBoard(BoardStyle.Rose))
        runCurrent()
        assertEquals(BoardStyle.Rose, settings.settings.value.board)
    }

    @Test
    fun `ads unlock a look of the shop once there have been enough, and it can be used`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Open(MenuPanel.Shop))
        runCurrent()
        repeat(3) {
            vm.send(MenuIntent.WatchFor(BoardStyle.Neon))
            runCurrent()
        }
        assertEquals(3, ads.rewarded)
        assertNull(vm.state.value.shopNote)
        vm.send(MenuIntent.Use(BoardStyle.Neon))
        runCurrent()
        assertEquals(BoardStyle.Honey, settings.settings.value.board)

        vm.send(MenuIntent.WatchFor(BoardStyle.Neon))
        runCurrent()
        assertEquals(ShopNote(BoardStyle.Neon, ShopNote.Kind.Unlocked), vm.state.value.shopNote)
        assertTrue(vm.state.value.canUse(BoardStyle.Neon))
        vm.send(MenuIntent.Use(BoardStyle.Neon))
        runCurrent()
        assertEquals(BoardStyle.Neon, settings.settings.value.board)
        // Nothing more to watch for it
        vm.send(MenuIntent.WatchFor(BoardStyle.Neon))
        runCurrent()
        assertEquals(4, ads.rewarded)
    }

    @Test
    fun `an ad not watched to the end, or none loaded, counts for nothing`() = runTest(main.dispatcher) {
        ads.earns = false
        vm.send(MenuIntent.Open(MenuPanel.Shop))
        runCurrent()
        vm.send(MenuIntent.WatchFor(BeadColors.Galaxy))
        runCurrent()
        assertEquals(ShopNote(BeadColors.Galaxy, ShopNote.Kind.Missed), vm.state.value.shopNote)
        assertEquals(emptyMap<Any, Int>(), shop.watched.value)
        ads.canReward.value = false
        runCurrent()
        vm.send(MenuIntent.WatchFor(BeadColors.Galaxy))
        runCurrent()
        assertEquals(ShopNote(BeadColors.Galaxy, ShopNote.Kind.NoAd), vm.state.value.shopNote)
        assertEquals(1, ads.rewarded)
    }

    @Test
    fun `without ads, a challenge reached unlocks its look for good`() = runTest(main.dispatcher) {
        val noAds = MenuViewModel(settings, stats, games, puzzles, achievements, UnlockAchievements(stats, puzzles, achievements), FindPuzzle(main.dispatcher), purchases, adPacing, FakeAds(offered = false), shop) { day }
        runCurrent()
        assertFalse(noAds.state.value.canUse(BeadColors.Galaxy))
        noAds.send(MenuIntent.WatchFor(BeadColors.Galaxy))
        runCurrent()
        assertEquals(0, ads.rewarded)
        stats.stats.update { it.copy(wins = mapOf(Level.Normal to 25)) }
        runCurrent()
        assertTrue(noAds.state.value.canUse(BeadColors.Galaxy))
        stats.stats.value = Stats()
        runCurrent()
        assertTrue(noAds.state.value.canUse(BeadColors.Galaxy))
        assertFalse(noAds.state.value.canUse(BoardStyle.Neon))
    }

    @Test
    fun `the ad privacy choices show where the network asks for them`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Open(MenuPanel.Settings))
        runCurrent()
        assertFalse(vm.state.value.adPrivacy)
        ads.privacyOptions.value = true
        runCurrent()
        assertTrue(vm.state.value.adPrivacy)
        vm.send(MenuIntent.AdPrivacy)
        runCurrent()
        assertEquals(1, ads.privacyShown)
    }

    @Test
    fun `a look of an achievement can be had sooner with ads`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Open(MenuPanel.Shop))
        runCurrent()
        repeat(3) {
            vm.send(MenuIntent.WatchFor(BoardStyle.Rose))
            runCurrent()
        }
        vm.send(MenuIntent.SetBoard(BoardStyle.Rose))
        runCurrent()
        assertEquals(BoardStyle.Rose, settings.settings.value.board)
    }

    @Test
    fun `wins from before there were achievements count, and clearing the stats takes none away`() = runTest(main.dispatcher) {
        stats.update { Stats(played = 12, wins = mapOf(Level.Hard to 10)) }
        vm
        runCurrent()
        val expected = setOf(Achievement.FirstWin, Achievement.TenWins, Achievement.BeatHard)
        assertEquals(expected, vm.state.value.unlocked)
        vm.send(MenuIntent.ResetStats)
        runCurrent()
        assertEquals(expected, vm.state.value.unlocked)
    }

    @Test
    fun `the next day brings a new puzzle`() = runTest(main.dispatcher) {
        vm
        runCurrent()
        assertTrue(vm.state.value.puzzleSolved)
        day++
        vm.send(MenuIntent.Refresh)
        assertFalse(vm.state.value.puzzleSolved)
    }

    @Test
    fun `the players' names are tidied, kept, and survive a reset`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.PlayTogether("Lina ", "A very long name indeed"))
        vm.send(MenuIntent.ResetSettings)
        runCurrent()
        assertEquals("Lina", settings.settings.value.nameOne)
        assertEquals("A very long", settings.settings.value.nameTwo)
    }

    @Test
    fun `quick changes to different settings all count`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.SetSound(false))
        vm.send(MenuIntent.SetVibration(false))
        vm.send(MenuIntent.SetLanguage(Language.French))
        vm.send(MenuIntent.SetTimer(30))
        vm.send(MenuIntent.SetBeadColors(BeadColors.Lemon))
        vm.send(MenuIntent.SetBackground(Background.Garden))
        runCurrent()
        val expected = Settings(sound = false, vibration = false, BeadColors.Lemon, Background.Garden, timer = 30, language = Language.French)
        assertEquals(expected, settings.settings.value)
        assertEquals(expected, vm.state.value.settings)
    }

    @Test
    fun `the settings open on the tab last used`() {
        vm.send(MenuIntent.Open(MenuPanel.Settings))
        assertEquals(SettingsTab.General, vm.state.value.tab)
        vm.send(MenuIntent.ShowTab(SettingsTab.Look))
        vm.send(MenuIntent.Back)
        assertEquals("a tab is not a step for Back", MenuPanel.Main, vm.state.value.panel)
        vm.send(MenuIntent.Open(MenuPanel.Settings))
        assertEquals(SettingsTab.Look, vm.state.value.tab)
    }

    @Test
    fun `resetting the settings keeps the language`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.SetLanguage(Language.Arabic))
        vm.send(MenuIntent.SetStarter(Starter.Cpu))
        vm.send(MenuIntent.SetHints(5))
        vm.send(MenuIntent.ResetSettings)
        runCurrent()
        assertEquals(Settings(language = Language.Arabic), settings.settings.value)
    }

    @Test
    fun `stats can be reset`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Open(MenuPanel.Stats))
        runCurrent()
        assertEquals(3, vm.state.value.stats.played)
        vm.send(MenuIntent.ResetStats)
        runCurrent()
        assertEquals(Stats(), vm.state.value.stats)
    }

    @Test
    fun `continue needs an unfinished game`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Continue)
        val game = SavedGame(Match(Mode.VsCpu).play(Move(0, 4)), Series(1, 0))
        games.save(game)
        runCurrent()
        vm.send(MenuIntent.Continue)
        assertEquals(MenuEffect.ContinueGame(game), vm.effects.first())
    }

    @Test
    fun `play asks for the game`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Play(Mode.VsCpu, Level.Hard))
        assertEquals(MenuEffect.StartGame(Mode.VsCpu, Level.Hard), vm.effects.first())
    }

    @Test
    fun `picking a game mode suggests the tutorial first, and once seen it isn't again`() = runTest(main.dispatcher) {
        val classic = MenuIntent.Open(MenuPanel.Modes)
        vm.send(classic)
        assertEquals(classic, vm.state.value.offer)
        assertEquals(MenuPanel.Main, vm.state.value.panel)

        vm.send(MenuIntent.Learn)
        assertEquals(MenuEffect.Learn, vm.effects.first())
        runCurrent()
        assertEquals(null, vm.state.value.offer)
        assertFalse(settings.settings.value.tutorialOffer)
    }

    @Test
    fun `skipping the tutorial goes on to the mode picked, and the next time doesn't ask`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Open(MenuPanel.Arcade))
        vm.send(MenuIntent.SkipTutorial)
        runCurrent()
        assertEquals(MenuPanel.Arcade, vm.state.value.panel)
        assertFalse(settings.settings.value.tutorialOffer)

        vm.send(MenuIntent.Back)
        vm.send(MenuIntent.Open(MenuPanel.Modes))
        assertEquals(null, vm.state.value.offer)
        assertEquals(MenuPanel.Modes, vm.state.value.panel)
    }

    @Test
    fun `closing the suggestion stays on the menu, and keeps it for next time`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.Open(MenuPanel.Modes))
        vm.send(MenuIntent.CloseOffer)
        runCurrent()
        assertEquals(null, vm.state.value.offer)
        assertEquals(MenuPanel.Main, vm.state.value.panel)
        assertTrue(settings.settings.value.tutorialOffer)
    }

    @Test
    fun `the other panels open without the suggestion`() {
        vm.send(MenuIntent.Open(MenuPanel.Settings))
        assertEquals(null, vm.state.value.offer)
        assertEquals(MenuPanel.Settings, vm.state.value.panel)
    }

    @Test
    fun `back from an arcade game's levels goes to arcade, and a normal game is normal again`() {
        val arcade = MenuState().show(MenuPanel.Arcade).show(MenuPanel.Level)
        assertEquals(true, arcade.arcade)
        assertEquals(MenuPanel.Arcade, arcade.parent)
        val main = arcade.show(arcade.parent).let { it.show(it.parent) }
        assertEquals(MenuPanel.Main, main.panel)
        assertEquals(false, main.show(MenuPanel.Modes).show(MenuPanel.Level).arcade)
    }

    @Test
    fun `buying remove ads takes them away, and a refusal or a pending payment says so`() = runTest(main.dispatcher) {
        purchases.answer = Buying.No
        vm.send(MenuIntent.RemoveAds)
        runCurrent()
        assertEquals(PurchaseNote.Failed, vm.state.value.purchaseNote)
        assertFalse(adPacing.pacing.value.adFree)
        purchases.answer = Buying.Pending
        vm.send(MenuIntent.RemoveAds)
        runCurrent()
        assertEquals(PurchaseNote.Pending, vm.state.value.purchaseNote)
        assertFalse(adPacing.pacing.value.adFree)
        purchases.answer = Buying.Paid
        vm.send(MenuIntent.RemoveAds)
        runCurrent()
        assertTrue(adPacing.pacing.value.adFree)
        assertTrue(vm.state.value.adFree)
        assertEquals(null, vm.state.value.purchaseNote)
    }

    @Test
    fun `restoring finds a purchase, or says there is none`() = runTest(main.dispatcher) {
        vm.send(MenuIntent.RestorePurchase)
        runCurrent()
        assertEquals(PurchaseNote.NothingToRestore, vm.state.value.purchaseNote)
        purchases.owns = true
        vm.send(MenuIntent.RestorePurchase)
        runCurrent()
        assertTrue(vm.state.value.adFree)
    }

    @Test
    fun `a purchase made before is found at start`() = runTest(main.dispatcher) {
        purchases.owns = true
        vm.state.value
        runCurrent()
        assertTrue(adPacing.pacing.value.adFree)
        assertTrue(vm.state.value.sellsAdRemoval)
    }
}
