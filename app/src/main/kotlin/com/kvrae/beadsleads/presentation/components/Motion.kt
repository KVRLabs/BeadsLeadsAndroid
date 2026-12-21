package com.kvrae.beadsleads.presentation.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.presentation.theme.BeadMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// The shop's animated looks: what moves inside the beads, on the boards and in the backgrounds

/** A moment the still pictures show: previews, screenshots and tests */
private const val STILL = 2.6f

/**
 * Seconds since it started, for an animated look while [on]; read it while drawing, so only the drawing is done
 * again. Still in previews, and where animations are off.
 */
@Composable
fun lookTime(on: Boolean = true): State<Float> {
    val time = remember { mutableFloatStateOf(STILL) }
    val still = LocalInspectionMode.current
    if (on && !still) LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { time.floatValue = STILL + (it - start) / 1000f }
    }
    return time
}

private const val TAU = 2 * PI.toFloat()

/** Drawn over a bead's body, inside its outline, before its shine */
internal fun DrawScope.beadMotion(motion: BeadMotion, color: Color, center: Offset, r: Float, t: Float) {
    when (motion) {
        // Stars going round a bright core
        BeadMotion.Galaxy -> {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), lerp(color, Color.White, 0.3f).copy(alpha = 0.25f), Color.Transparent), center, r * 0.55f), r * 0.55f, center)
            repeat(7) { i ->
                val turn = t * (0.35f + i * 0.05f) + i * 0.9f
                val reach = r * (0.25f + 0.09f * i)
                val at = center + Offset(cos(turn * TAU) * reach, sin(turn * TAU) * reach * 0.62f)
                val twinkle = 0.55f + 0.45f * sin((t * 2.2f + i) * TAU / 2)
                drawCircle(Color.White.copy(alpha = twinkle), r * (0.045f + 0.012f * (i % 3)), at)
            }
        }
        // Glowing cracks and a heart that throbs
        BeadMotion.Magma -> {
            val beat = 0.5f + 0.5f * sin(t * TAU * 0.8f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE27A).copy(alpha = 0.35f + 0.4f * beat), Color(0xFFFF8A1F).copy(alpha = 0.25f), Color.Transparent), center, r * 0.85f), r * 0.85f, center)
            repeat(3) { i ->
                val turn = t * 0.12f + i / 3f
                val from = center + Offset(cos(turn * TAU) * r * 0.15f, sin(turn * TAU) * r * 0.15f)
                val to = center + Offset(cos((turn + 0.06f) * TAU) * r * 0.78f, sin((turn + 0.06f) * TAU) * r * 0.78f)
                drawLine(Color(0xFFFFD25A).copy(alpha = 0.5f + 0.4f * beat), from, to, r * 0.07f, StrokeCap.Round)
            }
        }
    }
}

/** Neon's lines light up in turn, Crystal has a gleam sweeping across */
internal fun DrawScope.boardMotion(neon: Boolean, side: Float, lines: List<Pair<Offset, Offset>>, t: Float) {
    if (neon) {
        lines.forEachIndexed { i, (from, to) ->
            val glow = 0.5f + 0.5f * sin((t * 0.9f - i / lines.size.toFloat()) * TAU)
            val color = lerp(Color(0xFF3DF2FF), Color(0xFFFF4BD8), 0.5f + 0.5f * sin((t * 0.25f + i * 0.12f) * TAU))
            drawLine(color.copy(alpha = 0.25f * glow), from, to, side * 0.075f, StrokeCap.Round)
            drawLine(color.copy(alpha = 0.6f + 0.4f * glow), from, to, side * 0.02f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.7f * glow), from, to, side * 0.007f, StrokeCap.Round)
        }
    } else {
        val x = ((t * 0.28f) % 1.6f - 0.3f) * side * 1.4f
        val band = side * 0.28f
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color(0xFFD8F4FF).copy(alpha = 0.5f), Color.Transparent),
                Offset(x - band, x * 0.6f - band),
                Offset(x + band, x * 0.6f + band),
            ),
        )
    }
}

private class Mote(val x: Float, val y: Float, val speed: Float, val phase: Float, val size: Float)

private val MOTES = Random(11).let { r -> List(18) { Mote(r.nextFloat(), 0.15f + r.nextFloat() * 0.8f, 0.6f + r.nextFloat() * 0.8f, r.nextFloat(), 0.7f + r.nextFloat() * 0.6f) } }

/** Fireflies wandering and blinking, or stars falling */
internal fun DrawScope.sceneMotion(fireflies: Boolean, t: Float) {
    if (fireflies) {
        MOTES.forEach { m ->
            val at = Offset(
                (m.x + 0.04f * sin((t * 0.21f * m.speed + m.phase) * TAU)) * size.width,
                (m.y + 0.03f * sin((t * 0.33f * m.speed + m.phase * 2) * TAU)) * size.height,
            )
            val blink = (0.5f + 0.5f * sin((t * 0.5f * m.speed + m.phase) * TAU)).let { it * it }
            val r = 3.dp.toPx() * m.size
            drawCircle(Brush.radialGradient(listOf(Color(0xFFE6FF7A).copy(alpha = 0.55f * blink), Color.Transparent), at, r * 5), r * 5, at)
            drawCircle(Color(0xFFF7FFC9).copy(alpha = 0.3f + 0.7f * blink), r, at)
        }
    } else {
        MOTES.take(6).forEachIndexed { i, m ->
            // Each falls for a moment, then waits
            val cycle = 3.2f + i * 0.7f
            val k = ((t + m.phase * cycle) % cycle) / 0.9f
            if (k > 1f) return@forEachIndexed
            val from = Offset(m.x * size.width + size.width * 0.15f, m.y * size.height * 0.5f)
            val travel = Offset(-size.width * 0.35f, size.height * 0.22f)
            val head = from + travel * k
            val tail = head - travel * 0.25f
            val fade = sin(k * PI.toFloat())
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = fade)), tail, head), tail, head, 2.dp.toPx(), StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = fade), 2.5.dp.toPx(), head)
        }
    }
}
