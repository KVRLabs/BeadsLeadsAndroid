package com.kvrae.beadsleads.presentation.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.presentation.components.Backdrop
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LevelDots
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.scene
import com.kvrae.beadsleads.presentation.components.title
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun GameState.nameOf(player: Player) = stringResource(
    when {
        match.mode == Mode.VsCpu -> if (player == Player.One) R.string.you else R.string.cpu
        player == Player.One -> R.string.player_1
        else -> R.string.player_2
    },
)

@Composable
fun GameScreen(state: GameState, clock: StateFlow<Int?>, send: (GameIntent) -> Unit) {
    val match = state.match
    Box {
        Backdrop(state.settings.background.scene)
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (state.review != null) ReviewBar(state, state.review, send)
            else Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                RoundButton(Icons.Rounded.Pause, stringResource(R.string.pause), { send(GameIntent.Pause) })
                Row(
                    Modifier.outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 18.dp, vertical = 10.dp),
                    Arrangement.spacedBy(8.dp),
                    Alignment.CenterVertically,
                ) {
                    if (match.mode == Mode.VsCpu) {
                        LevelDots(match.level)
                        Label(stringResource(match.level.title), 18.sp)
                    } else Label(stringResource(R.string.vs_player), 18.sp)
                }
                RoundButton(
                    Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo), { send(GameIntent.Undo) },
                    Modifier.graphicsLayer { alpha = if (state.canUndo) 1f else 0.5f },
                )
                if (match.mode == Mode.VsCpu) {
                    HintButton(state.hintWait) { send(GameIntent.ShowHint) }
                } else {
                    val on = state.settings.sound
                    RoundButton(
                        if (on) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        stringResource(R.string.sound),
                        { send(GameIntent.ToggleSound) },
                    )
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp)) {
                val density = LocalDensity.current.density
                val stage = remember(constraints, density) {
                    Stage(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), density)
                }
                // In a review the board only shows: nobody's turn, with the better move lit up like a hint
                val shown = state.review?.let { state.copy(match = it.match, paused = true, hint = it.move?.better, timeUp = false) }
                Board(shown ?: state, clock, send, stage)
            }
        }
        if (state.paused) PauseMenu(send)
        if (state.resultShown && state.review == null) ResultCard(state, send)
    }
}

/** Faded while there is no hint, with the number of turns to wait */
@Composable
private fun HintButton(wait: Int, onClick: () -> Unit) {
    Box {
        RoundButton(
            Icons.Rounded.Lightbulb,
            if (wait == 0) stringResource(R.string.hint) else stringResource(R.string.hint_wait, wait),
            onClick,
            Modifier.graphicsLayer { alpha = if (wait == 0) 1f else 0.5f },
            Tone.Yellow,
        )
        if (wait > 0) {
            Box(Modifier.align(Alignment.BottomEnd).size(26.dp).outlined(Candy.Cream, 99.dp, 3.dp).clearAndSetSemantics {}, Alignment.Center) {
                Label("$wait", 14.sp)
            }
        }
    }
}
