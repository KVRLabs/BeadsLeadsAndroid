package com.kvrae.beadsleads

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kvrae.beadsleads.data.Background
import com.kvrae.beadsleads.data.DataStoreGameStore
import com.kvrae.beadsleads.ui.Candy
import com.kvrae.beadsleads.ui.GameScreen
import com.kvrae.beadsleads.ui.LocalBeads
import com.kvrae.beadsleads.ui.LocalClick
import com.kvrae.beadsleads.ui.MenuScreen
import com.kvrae.beadsleads.ui.SplashScreen
import com.kvrae.beadsleads.ui.palette
import com.kvrae.beadsleads.ui.parent
import kotlin.math.hypot

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels {
        viewModelFactory { initializer { GameViewModel(DataStoreGameStore(applicationContext)) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App(vm) }
    }
}

@Composable
private fun App(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    Cues(vm, state)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.setPaused(true) }

    BackHandler(state.screen == Screen.Game) { if (state.match.isOver) vm.leaveGame() else vm.setPaused(!state.paused) }
    BackHandler(state.screen == Screen.Menu && state.panel != MenuPanel.Main) { vm.open(state.panel.parent) }

    // The wipe: the B disc grows over the old screen, the new one takes its place, and the disc shrinks away
    var shown by remember { mutableStateOf(state.screen) }
    val wipe = remember { Animatable(0f) }
    LaunchedEffect(state.screen) {
        if (state.screen != shown) {
            wipe.animateTo(1f, tween(290, easing = FastOutSlowInEasing))
            shown = state.screen
        }
        wipe.animateTo(0f, tween(290, delayMillis = 40, easing = FastOutSlowInEasing))
    }

    val view = LocalView.current
    val darkIcons = shown == Screen.Menu || (shown == Screen.Game && state.settings.background == Background.Sand)
    (LocalContext.current as? ComponentActivity)?.window?.let { window ->
        SideEffect {
            WindowCompat.getInsetsController(window, view).run {
                isAppearanceLightStatusBars = darkIcons
                isAppearanceLightNavigationBars = darkIcons
            }
        }
    }

    CompositionLocalProvider(LocalBeads provides state.settings.beadColors.palette, LocalClick provides { vm.cue(Cue.Click) }) {
        Box(Modifier.fillMaxSize().background(Candy.Night), Alignment.Center) {
            when (shown) {
                Screen.Splash -> SplashScreen(vm::introDone)
                Screen.Menu -> MenuScreen(state, vm)
                Screen.Game -> GameScreen(state, vm)
            }
            if (wipe.value > 0f) {
                Image(
                    painterResource(R.drawable.wipe),
                    null,
                    Modifier.fillMaxSize().graphicsLayer {
                        // Fitted to the short side; grown until it covers the corners
                        val scale = wipe.value * 1.1f * hypot(size.width, size.height) / size.minDimension
                        scaleX = scale
                        scaleY = scale
                    },
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

/** Plays the sounds and vibrations the game asks for, as set in Settings */
@Composable
private fun Cues(vm: GameViewModel, state: UiState) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val settings by rememberUpdatedState(state.settings)
    val sfx = remember { Sfx(context) }
    DisposableEffect(Unit) { onDispose(sfx::release) }
    LaunchedEffect(Unit) {
        vm.cues.collect { cue ->
            if (settings.sound) sfx.play(cue)
            if (settings.vibration) {
                haptics.performHapticFeedback(
                    when (cue) {
                        Cue.Click, Cue.Tick -> HapticFeedbackType.ContextClick
                        Cue.Drop -> HapticFeedbackType.Confirm
                        Cue.Fail -> HapticFeedbackType.Reject
                        Cue.GameOver -> HapticFeedbackType.LongPress
                    },
                )
            }
        }
    }
}
