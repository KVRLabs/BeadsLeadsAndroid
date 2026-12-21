package com.kvrae.beadsleads.presentation.game

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.model.Settings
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
).let { name -> if (match.mode == Mode.VsPlayer) settings.nameOf(player).ifEmpty { name } else name }

private fun Settings.nameOf(player: Player) = if (player == Player.One) nameOne else nameTwo

@Composable
fun GameScreen(state: GameState, clock: StateFlow<Int?>, send: (GameIntent) -> Unit) {
    val match = state.match
    Box {
        Backdrop(state.settings.background.scene)
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (state.review != null) ReviewBar(state, state.review, send)
            else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                RoundButton(Icons.Rounded.Pause, stringResource(R.string.pause), { send(GameIntent.Pause) })
                Box(Modifier.weight(1f), Alignment.Center) {
                    Row(
                        Modifier.outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        Arrangement.spacedBy(8.dp),
                        Alignment.CenterVertically,
                    ) {
                        if (match.isArcade) Image(Icons.Rounded.Bolt, stringResource(R.string.arcade), Modifier.size(22.dp), colorFilter = ColorFilter.tint(Candy.Ink))
                        if (match.mode == Mode.VsCpu) {
                            // A match needs the room for its target
                            if (state.series.target == 0 && !match.isArcade) LevelDots(match.level)
                            Label(stringResource(match.level.title), 18.sp, Modifier.weight(1f, fill = false), fit = true)
                        } else Label(stringResource(R.string.vs_player), 18.sp, Modifier.weight(1f, fill = false), fit = true)
                        if (state.series.target > 0) {
                            val label = stringResource(R.string.first_to_wins, state.series.target)
                            Row(Modifier.clearAndSetSemantics { contentDescription = label }, verticalAlignment = Alignment.CenterVertically) {
                                Image(Icons.Rounded.EmojiEvents, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Candy.Ink))
                                Label("${state.series.target}", 18.sp)
                            }
                        }
                    }
                }
                if (state.settings.undo) {
                    val wait = state.undoWait
                    val ad = state.mayOffer(AdOffer.Undo)
                    WaitButton(
                        Icons.AutoMirrored.Rounded.Undo,
                        when {
                            wait == 0 -> stringResource(R.string.undo)
                            ad -> stringResource(R.string.undo_wait_ad, wait)
                            else -> stringResource(R.string.undo_wait, wait)
                        },
                        wait, state.canUndo || ad, Tone.Cream,
                    ) { send(if (ad) GameIntent.OfferAd(AdOffer.Undo) else GameIntent.Undo) }
                }
                if (match.mode == Mode.VsCpu && state.settings.hintEvery > 0) {
                    val wait = state.hintWait
                    val ad = state.mayOffer(AdOffer.Hint)
                    WaitButton(
                        Icons.Rounded.Lightbulb,
                        when {
                            wait == 0 -> stringResource(R.string.hint)
                            ad -> stringResource(R.string.hint_wait_ad, wait)
                            else -> stringResource(R.string.hint_wait, wait)
                        },
                        wait, wait == 0 || ad, Tone.Yellow,
                    ) { send(if (ad) GameIntent.OfferAd(AdOffer.Hint) else GameIntent.ShowHint) }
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
        if (state.adOffer != null) { if (!state.watching) AdOfferCard(state.adOffer, state.adMissed, send) }
        else if (state.choosingLevel) LevelChoice(match.isArcade, send)
        else if (state.paused) PauseMenu(state.series.target > 0, match.fairStart, send)
        else if (state.resultShown && state.review == null) ResultCard(state, send)
    }
}

/** A help with a pause between uses: faded while it isn't [ready], with the number of turns to [wait] */
@Composable
private fun WaitButton(icon: ImageVector, label: String, wait: Int, ready: Boolean, tone: Tone, onClick: () -> Unit) {
    Box {
        RoundButton(icon, label, onClick, Modifier.graphicsLayer { alpha = if (ready) 1f else 0.5f }, tone)
        if (wait > 0) {
            Box(Modifier.align(Alignment.BottomEnd).size(26.dp).outlined(Candy.Cream, 99.dp, 3.dp).clearAndSetSemantics {}, Alignment.Center) {
                Label("$wait", 14.sp)
            }
        }
    }
}
