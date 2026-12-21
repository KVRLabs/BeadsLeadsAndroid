package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

internal val Power.title get() = when (this) {
    Power.Jump -> R.string.jump
    Power.Freeze -> R.string.freeze
    Power.Swap -> R.string.swap
}
internal val Power.text get() = when (this) {
    Power.Jump -> R.string.jump_text
    Power.Freeze -> R.string.freeze_text
    Power.Swap -> R.string.swap_text
}

/** What to do next, once it is picked */
internal val Power.prompt get() = when (this) {
    Power.Jump -> R.string.jump_prompt
    Power.Freeze -> R.string.freeze_prompt
    Power.Swap -> R.string.swap_prompt
}

/** What has just happened */
internal val Power.done get() = when (this) {
    Power.Jump -> R.string.jump_done
    Power.Freeze -> R.string.freeze_done
    Power.Swap -> R.string.swap_done
}
internal val Power.icon get() = when (this) {
    Power.Jump -> Icons.Rounded.RocketLaunch
    Power.Freeze -> Icons.Rounded.AcUnit
    Power.Swap -> Icons.Rounded.SwapHoriz
}
internal val Power.tone get() = when (this) {
    Power.Jump -> Tone.Green
    Power.Freeze -> Tone.Blue
    Power.Swap -> Tone.Red
}

/** A player's powers, in the holes their beads have left. Used ones stay, faded, so both can see what is left. */
@Composable
internal fun Powers(player: Player, state: GameState, stage: Stage, armed: Power?, onPick: (Power) -> Unit) {
    val arcade = state.match.arcade ?: return
    if (state.match.beads.isPlacing(player)) return
    val turn = state.canPlay && state.match.turn == player
    val used = stringResource(R.string.power_used)
    val beat by rememberInfiniteTransition(label = "power").animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "beat")
    val size = with(LocalDensity.current) { (stage.bead * 1.08f).toDp() }
    Power.entries.forEach { power ->
        val left = power in arcade[player]
        val lit = turn && (power == armed || armed == null && power == state.hint?.power)
        Box(Modifier.centredOn { stage.tray(player)[power.ordinal] + Offset(0f, stage.bead * 0.04f) }) {
            RoundButton(
                power.icon,
                stringResource(power.title),
                { if (turn) onPick(power) },
                Modifier
                    .enter(power.ordinal)
                    .graphicsLayer { alpha = if (!left) 0.3f else if (turn) 1f else 0.65f }
                    .drawBehind {
                        if (lit) drawCircle(Candy.Yellow, this.size.width / 2 + (5 + 3 * beat).dp.toPx(), center)
                    }
                    .semantics {
                        selected = power == armed
                        if (!left) stateDescription = used
                    },
                power.tone,
                size,
            )
        }
    }
}
