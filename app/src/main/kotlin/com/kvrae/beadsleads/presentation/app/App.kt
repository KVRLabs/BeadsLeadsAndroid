package com.kvrae.beadsleads.presentation.app

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.presentation.ads.PretendAdCard
import com.kvrae.beadsleads.presentation.ads.PretendAds
import com.kvrae.beadsleads.presentation.components.scene
import com.kvrae.beadsleads.presentation.feedback.LocalFeedback
import com.kvrae.beadsleads.presentation.feedback.rememberFeedback
import com.kvrae.beadsleads.presentation.game.GameEffect
import com.kvrae.beadsleads.presentation.game.GameIntent
import com.kvrae.beadsleads.presentation.game.GameScreen
import com.kvrae.beadsleads.presentation.game.GameViewModel
import com.kvrae.beadsleads.presentation.locale.Localized
import com.kvrae.beadsleads.presentation.menu.MenuEffect
import com.kvrae.beadsleads.presentation.menu.MenuIntent
import com.kvrae.beadsleads.presentation.menu.MenuPanel
import com.kvrae.beadsleads.presentation.menu.MenuScreen
import com.kvrae.beadsleads.presentation.menu.MenuViewModel
import com.kvrae.beadsleads.presentation.puzzle.PuzzleEffect
import com.kvrae.beadsleads.presentation.puzzle.PuzzleIntent
import com.kvrae.beadsleads.presentation.puzzle.PuzzleScreen
import com.kvrae.beadsleads.presentation.puzzle.PuzzleViewModel
import com.kvrae.beadsleads.presentation.splash.SplashScreen
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalBeads
import com.kvrae.beadsleads.presentation.theme.palette
import com.kvrae.beadsleads.presentation.tutorial.TutorialEffect
import com.kvrae.beadsleads.presentation.tutorial.TutorialIntent
import com.kvrae.beadsleads.presentation.tutorial.TutorialScreen
import com.kvrae.beadsleads.presentation.tutorial.TutorialViewModel
import kotlin.math.hypot

/** Shows the screens and carries what one asks of another: the menu starts games, a game ends in the menu */
@Composable
fun App(app: AppViewModel, menu: MenuViewModel, game: GameViewModel, tutorial: TutorialViewModel, puzzle: PuzzleViewModel, pretend: PretendAds? = null) {
    val state by app.state.collectAsStateWithLifecycle()
    val menuState by menu.state.collectAsStateWithLifecycle()
    val gameState by game.state.collectAsStateWithLifecycle()
    val tutorialState by tutorial.state.collectAsStateWithLifecycle()
    val puzzleState by puzzle.state.collectAsStateWithLifecycle()
    val feedback = rememberFeedback(state.settings)

    LaunchedEffect(Unit) {
        menu.effects.collect { effect ->
            when (effect) {
                is MenuEffect.StartGame -> {
                    game.send(GameIntent.Start(effect.mode, effect.level, effect.firstTo, effect.arcade))
                    app.send(AppIntent.ShowGame)
                }
                MenuEffect.Learn -> {
                    tutorial.send(TutorialIntent.Start)
                    app.send(AppIntent.ShowTutorial)
                }
                is MenuEffect.SolvePuzzle -> {
                    puzzle.send(PuzzleIntent.Start(effect.number))
                    app.send(AppIntent.ShowPuzzle)
                }
                is MenuEffect.ContinueGame -> {
                    game.send(GameIntent.Continue(effect.game))
                    app.send(AppIntent.ShowGame)
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        game.effects.collect { effect ->
            when (effect) {
                is GameEffect.Feedback -> feedback(effect.cue)
                GameEffect.Exit -> {
                    menu.send(MenuIntent.Open(MenuPanel.Main))
                    app.send(AppIntent.ShowMenu)
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        tutorial.effects.collect { effect ->
            when (effect) {
                is TutorialEffect.Feedback -> feedback(effect.cue)
                is TutorialEffect.Exit -> {
                    menu.send(MenuIntent.Open(if (effect.toGame) MenuPanel.Modes else MenuPanel.Main))
                    app.send(AppIntent.ShowMenu)
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        puzzle.effects.collect { effect ->
            when (effect) {
                is PuzzleEffect.Feedback -> feedback(effect.cue)
                PuzzleEffect.Exit -> {
                    menu.send(MenuIntent.Open(MenuPanel.Puzzles))
                    app.send(AppIntent.ShowMenu)
                }
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { menu.send(MenuIntent.Refresh) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { game.send(GameIntent.Pause) }

    BackHandler(state.screen == Screen.Game) { game.send(GameIntent.Back) }
    BackHandler(state.screen == Screen.Tutorial) { tutorial.send(TutorialIntent.Leave) }
    BackHandler(state.screen == Screen.Puzzle) { puzzle.send(PuzzleIntent.Leave) }
    BackHandler(state.screen == Screen.Menu && menuState.panel != MenuPanel.Main) { menu.send(MenuIntent.Back) }
    // After the one above, so it's asked first
    BackHandler(state.screen == Screen.Menu && menuState.offer != null) { menu.send(MenuIntent.CloseOffer) }

    // The wipe: a disc with the game's logo grows over the old screen, the new one takes its place, and the disc shrinks away
    var shown by remember { mutableStateOf(state.screen) }
    val wipe = remember { Animatable(0f) }
    LaunchedEffect(state.screen) {
        if (state.screen != shown) {
            wipe.animateTo(1f, tween(290, easing = FastOutSlowInEasing))
            shown = state.screen
        }
        // Held a moment, so the logo is seen
        wipe.animateTo(0f, tween(290, delayMillis = 140, easing = FastOutSlowInEasing))
    }

    val view = LocalView.current
    val darkIcons = shown == Screen.Menu || (shown != Screen.Splash && state.settings.background.scene.light)
    (LocalContext.current as? ComponentActivity)?.window?.let { window ->
        SideEffect {
            WindowCompat.getInsetsController(window, view).run {
                isAppearanceLightStatusBars = darkIcons
                isAppearanceLightNavigationBars = darkIcons
            }
        }
    }

    Localized(state.settings.language) {
        CompositionLocalProvider(LocalBeads provides state.settings.beadColors.palette.copy(marks = state.settings.marks), LocalFeedback provides feedback) {
            Box(Modifier.fillMaxSize().background(Candy.Night), Alignment.Center) {
                when (shown) {
                    Screen.Splash -> SplashScreen { app.send(AppIntent.IntroDone) }
                    Screen.Menu -> MenuScreen(menuState, menu::send)
                    Screen.Game -> GameScreen(gameState, game.clock, game::send)
                    Screen.Tutorial -> TutorialScreen(tutorialState, tutorial::send)
                    Screen.Puzzle -> PuzzleScreen(puzzleState, puzzle::send)
                }
                if (wipe.value > 0f) {
                    val logo = painterResource(R.drawable.logo)
                    Canvas(Modifier.fillMaxSize()) {
                        // Grown until it covers the corners
                        val radius = wipe.value * 1.1f * hypot(size.width, size.height) / 2
                        drawCircle(Candy.Ink, radius)
                        drawCircle(Candy.Yellow, (radius - 10.dp.toPx()).coerceAtLeast(0f))
                        // The logo pops up once the disc is wide enough to hold it, with a small overshoot
                        val pop = ((wipe.value - 0.3f) / 0.7f).coerceIn(0f, 1f).let { 1 - (1 - it) * (1 - it) * (1 - 2.2f * it) }
                        val width = minOf(size.width * 0.72f, 300.dp.toPx(), radius * 1.5f) * pop
                        if (width > 0f) {
                            val logoSize = Size(width, width * logo.intrinsicSize.height / logo.intrinsicSize.width)
                            translate(center.x - logoSize.width / 2, center.y - logoSize.height / 2) {
                                with(logo) { draw(logoSize, alpha = pop.coerceIn(0f, 1f)) }
                            }
                        }
                    }
                }
                // Debug builds: where an ad would be, over everything
                pretend?.showing?.collectAsStateWithLifecycle()?.value?.let { PretendAdCard(it) }
            }
        }
    }
}
