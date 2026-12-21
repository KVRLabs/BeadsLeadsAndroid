package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.presentation.theme.Candy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** A ring spreading from where the last bead landed */
@Composable
internal fun LandingRing(state: GameState, stage: Stage) {
    val last = state.match.last ?: return
    val spread = remember(state.match.moves) { Animatable(0f) }
    LaunchedEffect(state.match.moves) {
        delay((if (state.match.mode == Mode.VsCpu && last.bead > 2) 220L else 60L) + state.match.strikeDelay)
        spread.animateTo(1f, tween(560))
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = spread.value
        if (t > 0 && t < 1) drawCircle(Color.White.copy(alpha = 0.9f * (1 - t)), stage.bead * (0.2f + 0.75f * t), stage.point(last.to), style = Stroke(4.dp.toPx()))
    }
}

@Composable
internal fun WinningLine(stage: Stage, line: List<Int>) {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drawn.animateTo(1f, tween(520, delayMillis = 250)) }
    Canvas(Modifier.fillMaxSize().zIndex(1.5f)) {
        if (drawn.value == 0f) return@Canvas
        val from = stage.point(line.first())
        val to = from + (stage.point(line.last()) - from) * drawn.value
        drawLine(Candy.Ink, from, to, stage.bead * 0.36f, StrokeCap.Round)
        drawLine(Candy.Yellow, from, to, stage.bead * 0.2f, StrokeCap.Round)
    }
}

private class Piece(val move: Offset, val turn: Float, val size: Float, val color: Color, val round: Boolean, val delay: Float)

@Composable
internal fun Confetti(stage: Stage, color: Color) {
    val pieces = remember {
        List(40) { i ->
            val angle = i / 40f * 2 * PI.toFloat() + Random.nextFloat() * 0.4f
            val reach = stage.board.width * (0.4f + Random.nextFloat() * 0.6f)
            Piece(
                Offset(cos(angle), sin(angle)) * reach - Offset(0f, stage.board.width * 0.2f),
                Random.nextFloat() * 540 - 270,
                8 + Random.nextFloat() * 11,
                listOf(Candy.Yellow, color, Color.White)[i % 3],
                i % 2 == 0,
                Random.nextFloat() * 0.1f,
            )
        }
    }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(1500, easing = LinearEasing)) }
    Canvas(Modifier.fillMaxSize().zIndex(2f)) {
        if (time.value == 1f) return@Canvas
        pieces.forEach { p ->
            val t = ((time.value - p.delay) / 0.9f).coerceIn(0f, 1f)
            if (t == 0f) return@forEach
            val out = 1 - (1 - t) * (1 - t) * (1 - t)
            val at = stage.board.center + p.move * out + Offset(0f, stage.board.width * 0.25f * t * t)
            val alpha = ((1 - t) / 0.3f).coerceAtMost(1f)
            val s = p.size.dp.toPx() * (0.3f + 0.7f * out)
            val line = 2.dp.toPx()
            if (p.round) {
                drawCircle(Candy.Ink, s / 2, at, alpha)
                drawCircle(p.color, s / 2 - line, at, alpha)
            } else rotate(p.turn * out, at) {
                val box = Size(s, s * 0.6f)
                val corner = at - Offset(box.width / 2, box.height / 2)
                drawRect(Candy.Ink, corner, box, alpha)
                drawRect(p.color, corner + Offset(line, line), Size(box.width - 2 * line, box.height - 2 * line), alpha)
            }
        }
    }
}
