package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.presentation.components.InkText
import com.kvrae.beadsleads.presentation.components.rays
import com.kvrae.beadsleads.presentation.theme.Candy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** How long a power is shown, in milliseconds. The next turn's counter waits for it. */
internal const val POWER_TIME = 1300

/** The part of it after which the power hits its bead */
private const val STRIKE = 0.58f

/** How long the CPU's beads wait before they move, so they do when its power hits */
internal val Match.strikeDelay get() = if (mode == Mode.VsCpu) bannerTime else 0

/** How long the last move's power is announced before it hits: not at all to the player who picked it against the CPU */
internal val Match.bannerTime get() = last.let { if (it?.power == null || mode == Mode.VsCpu && it.player == Player.One) 0 else (POWER_TIME * STRIKE).toInt() }

private class Shown(val move: Move, val power: Power, val from: Int)

/** From 0 to 1 while [t] goes from [start] to [end] */
private fun part(t: Float, start: Float, end: Float) = ((t - start) / (end - start)).coerceIn(0f, 1f)
private fun smooth(t: Float) = t * t * (3 - 2 * t)

/**
 * A power being used, over the whole screen: its icon comes from the player's button to the middle, with their name, then
 * hits the bead. Who plays against the CPU knows what they picked themselves, so theirs only hits.
 */
@Composable
internal fun PowerEffect(state: GameState, stage: Stage) {
    val match = state.match
    val before = remember { arrayOf(match) }
    val time = remember { Animatable(0f) }
    var shown by remember { mutableStateOf<Shown?>(null) }
    LaunchedEffect(match) {
        val old = before[0]
        before[0] = match
        shown = null
        val move = match.last ?: return@LaunchedEffect
        // Only as it is played: not after taking a move back or coming back to a game
        if (move.power == null || match.moves != old.moves + 1 || match.history.dropLast(1) != old.history) return@LaunchedEffect
        val start = if (match.bannerTime == 0) STRIKE else 0f
        time.snapTo(start)
        shown = Shown(move, checkNotNull(move.power), old.beads[move.bead])
        time.animateTo(1f, tween((POWER_TIME * (1 - start)).toInt(), easing = LinearEasing))
        shown = null
    }

    val now = shown ?: return
    val icon = rememberVectorPainter(now.power.icon)
    val color = now.power.tone.fill
    val from = stage.point(now.from)
    val to = stage.point(now.move.to)
    val middle = stage.board.center
    val button = stage.tray(now.move.player)[now.power.ordinal]
    Box(Modifier.fillMaxSize().zIndex(4f).clearAndSetSemantics {}) {
        Canvas(Modifier.fillMaxSize()) {
            val t = time.value
            val banner = part(t, 0f, 0.12f) * (1 - part(t, 0.5f, STRIKE))
            // Larger than the stage: the bar above it dims too
            val corner = Offset(-size.width, -size.height)
            val whole = Size(size.width * 3, size.height * 3)
            if (banner > 0) {
                drawRect(Candy.Ink, corner, whole, alpha = 0.6f * banner)
                translate(middle.x - center.x, middle.y - center.y) { rays(stage.board.width * 0.75f, t * 90, 0.5f * banner) }
            }

            val hit = part(t, STRIKE, 1f)
            if (hit > 0) {
                drawRect(color, corner, whole, alpha = 0.35f * (1 - hit))
                when (now.power) {
                    Power.Jump -> flight(from, to, stage.bead, hit, color)
                    Power.Freeze -> frost(to, stage.bead, hit, icon)
                    Power.Swap -> turn(from, to, stage.bead, hit, color)
                }
            } else {
                // Button, middle, bead
                val arrive = smooth(part(t, 0f, 0.18f))
                val leave = part(t, 0.46f, STRIKE).let { it * it }
                val at = lerp(lerp(button, middle, arrive), to, leave)
                val big = stage.bead * 0.95f
                val small = stage.bead * 0.5f
                val pop = 1 + 0.25f * sin(part(t, 0.14f, 0.3f) * PI.toFloat())
                badge(at, (small + (big - small) * arrive * (1 - leave)) * pop, color, icon)
            }
        }
        Column(
            Modifier
                .centredOn { middle + Offset(0f, stage.board.width * 0.36f) }
                .graphicsLayer {
                    val seen = part(time.value, 0.12f, 0.22f) * (1 - part(time.value, 0.46f, 0.54f))
                    alpha = seen
                    scaleX = 0.7f + 0.3f * seen
                    scaleY = scaleX
                },
            Arrangement.spacedBy(2.dp),
            Alignment.CenterHorizontally,
        ) {
            InkText(state.nameOf(now.move.player), 20.sp)
            InkText(stringResource(now.power.title), 40.sp)
        }
    }
}

private fun DrawScope.badge(at: Offset, radius: Float, color: Color, icon: VectorPainter) {
    drawCircle(Candy.Ink, radius + 4.dp.toPx(), at)
    drawCircle(Color.White, radius, at)
    drawCircle(color, radius - 4.dp.toPx(), at)
    stamp(icon, at, radius * 1.15f, Color.White, 1f)
}

private fun DrawScope.stamp(icon: VectorPainter, at: Offset, side: Float, color: Color, alpha: Float) =
    translate(at.x - side / 2, at.y - side / 2) { with(icon) { draw(Size(side, side), alpha, ColorFilter.tint(color)) } }

/** A jump: a trail of puffs over an arc, and rings where it lands */
private fun DrawScope.flight(from: Offset, to: Offset, bead: Float, t: Float, color: Color) {
    repeat(12) { i ->
        // Short of the bead itself
        val along = i / 14f
        val at = lerp(from, to, along) - Offset(0f, sin(along * PI.toFloat()) * bead * 0.9f)
        val fade = (1 - part(t, along * 0.4f, along * 0.4f + 0.6f)) * part(t, along * 0.3f, along * 0.3f + 0.05f)
        val r = bead * (0.1f + 0.14f * along)
        drawCircle(Candy.Ink, r + 2.dp.toPx(), at, alpha = fade)
        drawCircle(if (i % 2 == 0) Color.White else color, r, at, alpha = fade)
    }
    rings(to, bead, t, color)
}

/** A freeze: snowflakes burst from the bead and the edges of the screen ice over */
private fun DrawScope.frost(at: Offset, bead: Float, t: Float, flake: VectorPainter) {
    val ice = Color(0xFFD8F3FF)
    val edge = sin(part(t, 0f, 1f) * PI.toFloat())
    drawRect(
        Brush.radialGradient(0.55f to Color.Transparent, 1f to ice, center = center, radius = size.maxDimension * 0.62f),
        Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3), alpha = 0.9f * edge,
    )
    repeat(10) { i ->
        val angle = i / 10f * 2 * PI.toFloat()
        val reach = bead * (0.5f + (if (i % 2 == 0) 2.1f else 1.4f) * smooth(t))
        val side = bead * (if (i % 2 == 0) 0.5f else 0.34f)
        val spot = at + Offset(cos(angle), sin(angle)) * reach
        stamp(flake, spot + Offset(0f, 2.dp.toPx()), side * 1.1f, Color(0xFF1C5FA8), 1 - t)
        stamp(flake, spot, side, Color.White, 1 - t * t)
    }
    rings(at, bead, t, ice)
}

/** A swap: two arrows chase each other around both beads */
private fun DrawScope.turn(from: Offset, to: Offset, bead: Float, t: Float, color: Color) {
    val middle = lerp(from, to, 0.5f)
    val radius = (to - from).getDistance() / 2 + bead * 0.75f
    val fade = 1 - part(t, 0.6f, 1f)
    val oval = Size(radius * 2, radius * 2)
    val spin = smooth(t) * 270
    for ((width, paint) in listOf(13.dp.toPx() to Candy.Ink, 7.dp.toPx() to Color.White)) repeat(2) { i ->
        val start = spin + i * 180f
        drawArc(paint, start, 115f, false, middle - Offset(radius, radius), oval, fade, Stroke(width, cap = StrokeCap.Round))
        // The arrow's head
        val end = (start + 115f) * PI.toFloat() / 180
        val tip = middle + Offset(cos(end), sin(end)) * radius
        for (side in listOf(-1, 1)) {
            val back = end - PI.toFloat() / 2 + side * 0.7f
            drawLine(paint, tip, tip + Offset(cos(back), sin(back)) * bead * 0.36f, width, StrokeCap.Round, alpha = fade)
        }
    }
    rings(from, bead, t, color)
    rings(to, bead, t, color)
}

private fun DrawScope.rings(at: Offset, bead: Float, t: Float, color: Color) = repeat(2) { i ->
    val grown = part(t, i * 0.2f, 0.7f + i * 0.2f)
    if (grown > 0 && grown < 1) {
        drawCircle(Candy.Ink, bead * (0.5f + 1.1f * grown), at, 1 - grown, Stroke(9.dp.toPx() * (1 - grown)))
        drawCircle(if (i == 0) Color.White else color, bead * (0.5f + 1.1f * grown), at, 1 - grown, Stroke(5.dp.toPx() * (1 - grown)))
    }
}
