package com.kvrae.beadsleads.presentation.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.domain.model.Settings

/** Moments with a sound or a vibration */
enum class Cue {
    Click, Drop, Fail, GameOver,

    /** The counter nears its end, then reaches its last seconds, then zero */
    Tick, TickLast, TimeUp,

    /** The powers of an arcade game */
    Jump, Freeze, Swap,
}

/** How a move sounds */
val Move.cue get() = when (power) {
    null -> Cue.Drop
    Power.Jump -> Cue.Jump
    Power.Freeze -> Cue.Freeze
    Power.Swap -> Cue.Swap
}

/** Gives a cue, if sound or vibration is on. Every button uses it to click. */
val LocalFeedback = staticCompositionLocalOf<(Cue) -> Unit> { {} }

/** Plays sounds and vibrations as set in Settings */
@Composable
fun rememberFeedback(settings: Settings): (Cue) -> Unit {
    val context = LocalContext.current
    val haptics by rememberUpdatedState(LocalHapticFeedback.current)
    val current by rememberUpdatedState(settings)
    val sfx = remember { Sfx(context) }
    DisposableEffect(Unit) { onDispose(sfx::release) }
    return remember {
        feedback@{ cue ->
            if (current.sound) sfx.play(cue)
            if (current.vibration) {
                haptics.performHapticFeedback(
                    when (cue) {
                        // The first ticks are only heard: a buzz is kept for the last seconds
                        Cue.Tick -> return@feedback
                        Cue.Click, Cue.TickLast -> HapticFeedbackType.ContextClick
                        Cue.Drop, Cue.Jump, Cue.Freeze, Cue.Swap -> HapticFeedbackType.Confirm
                        Cue.Fail, Cue.TimeUp -> HapticFeedbackType.Reject
                        Cue.GameOver -> HapticFeedbackType.LongPress
                    },
                )
            }
        }
    }
}
