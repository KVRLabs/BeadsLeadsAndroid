package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.presentation.theme.Candy
import kotlinx.coroutines.flow.MutableStateFlow

/** The game's own board without the players' cards, for the tutorial and the puzzles. A finger shows the [hint]. */
@Composable
internal fun GuidedBoard(match: Match, hint: Move?, settings: Settings, onPlay: (Move) -> Unit, modifier: Modifier) {
    val noClock = remember { MutableStateFlow<Int?>(null) }
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current.density
        val stage = remember(constraints, density) {
            Stage(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), density, withCards = false)
        }
        Board(
            GameState(match, active = true, hint = hint, settings = settings),
            noClock,
            { if (it is GameIntent.Play) onPlay(it.move) },
            stage,
            guided = true,
        )
        if (hint != null) Finger(stage, match, hint)
    }
}

/** A fingertip that presses the bead, drags it along and lets go, over and over. With a power, it taps that first. */
@Composable
private fun Finger(stage: Stage, match: Match, move: Move) {
    val time by rememberInfiniteTransition(label = "finger").animateFloat(0f, 1f, infiniteRepeatable(tween(if (move.power == null) 2000 else 3200, easing = LinearEasing)), label = "time")
    Canvas(Modifier.fillMaxSize()) {
        val start = if (move.power == null) 0.2f else 0.5f
        val path = FastOutSlowInEasing.transform(((time - start) / (0.7f - start)).coerceIn(0f, 1f))
        val alpha = minOf(time / 0.15f, (1 - time) / 0.2f, 1f).coerceAtLeast(0f)
        val bead = stage.rest(match.beads, move.bead)
        val at = move.power?.takeIf { time < 0.5f }?.let { power ->
            // On the power's button, then over to the bead
            lerp(stage.tray(move.player)[power.ordinal], bead, FastOutSlowInEasing.transform(((time - 0.25f) / 0.2f).coerceIn(0f, 1f)))
        } ?: lerp(bead, stage.point(move.to), path)
        val r = stage.bead * 0.3f
        drawCircle(Candy.Ink, r, at, alpha * 0.85f)
        drawCircle(Color.White, r - 3.dp.toPx(), at, alpha * 0.9f)
        drawCircle(Color.White, r * 1.5f, at, alpha * 0.3f)
    }
}
