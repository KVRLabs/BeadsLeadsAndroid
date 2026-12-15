package com.kvrae.beadsleads.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.presentation.theme.Candy
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// The pictures of the game, all drawn in code: sharp on every screen, and nothing to ship

/** A sky over rolling hills, with small things scattered about */
enum class Scene(
    internal val sky: List<Color>,
    /** From the back to the front */
    internal val hills: List<Color>,
    internal val scatter: Color,
    /** Dark icons in the system bars read better over it */
    val light: Boolean,
) {
    Sunset(listOf(Color(0xFFFFF0C4), Color(0xFFFFD08A), Color(0xFFFFAD7A)), listOf(Color(0xFFFFB56B), Color(0xFFFF9763), Color(0xFFF57C5E)), Color.White, true),
    Sand(listOf(Color(0xFFFFF6E0), Color(0xFFFBE3B5)), listOf(Color(0xFFF8D79C), Color(0xFFF3C985), Color(0xFFECB96F)), Color(0xFFD9A35C), true),
    Garden(listOf(Color(0xFF63C384), Color(0xFF3B9C70)), listOf(Color(0xFF33906A), Color(0xFF287D5E), Color(0xFF1E6A52)), Color(0xFFB9F0B0), false),
}

val Background.scene get() = if (this == Background.Sand) Scene.Sand else Scene.Garden

@Composable
fun Scenery(scene: Scene, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val sky = Brush.verticalGradient(scene.sky)
            val sun = Offset(size.width / 2, size.height * 0.26f)
            val glow = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), sun, size.maxDimension * 0.5f)
            val hills = scene.hills.mapIndexed { i, color -> hill(size, 0.70f + i * 0.1f, 0.035f, 1.1f + i * 0.35f, 0.6f + i * 2.1f) to color }
            // The same places every time, so nothing jumps when the screen is drawn again
            val random = Random(7)
            val bits = List(26) { Triple(Offset(random.nextFloat() * size.width, random.nextFloat() * size.height), 0.6f + random.nextFloat() * 0.8f, random.nextFloat() * 360) }
            onDrawBehind {
                drawRect(sky)
                drawRect(glow)
                if (scene == Scene.Sunset) rays(sun, size.maxDimension * 0.75f)
                hills.forEach { (path, color) -> drawPath(path, color) }
                bits.forEach { (at, scale, turn) -> bit(scene, at, scale, turn) }
            }
        },
    )
}

/** Everything below a wavy line [top] of the way down */
private fun hill(size: Size, top: Float, height: Float, waves: Float, shift: Float) = Path().apply {
    moveTo(0f, size.height)
    for (i in 0..48) {
        val x = i / 48f
        lineTo(x * size.width, size.height * (top + height * sin(x * waves * 2 * PI.toFloat() + shift)))
    }
    lineTo(size.width, size.height)
    close()
}

private fun DrawScope.rays(center: Offset, radius: Float) {
    val brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center, radius)
    repeat(12) { drawArc(brush, it * 30f, 13f, true, center - Offset(radius, radius), Size(radius * 2, radius * 2)) }
}

/** Sparkles at sunset, pebbles on the sand, sprigs of two leaves in the garden */
private fun DrawScope.bit(scene: Scene, at: Offset, scale: Float, turn: Float) {
    val r = 4.dp.toPx() * scale
    when (scene) {
        Scene.Sunset -> drawCircle(scene.scatter.copy(alpha = 0.4f), r * 0.7f, at)
        Scene.Sand -> drawOval(scene.scatter.copy(alpha = 0.35f), at, Size(r * 1.7f, r))
        Scene.Garden -> rotate(turn, at) {
            val leaf = Size(r * 2.6f, r * 1.2f)
            rotate(-28f, at) { drawOval(scene.scatter.copy(alpha = 0.32f), at - Offset(0f, leaf.height / 2), leaf) }
            rotate(208f, at) { drawOval(scene.scatter.copy(alpha = 0.22f), at - Offset(0f, leaf.height / 2), leaf) }
        }
    }
}

/** Centres of the points on the board, as fractions of its size */
private val GRID = floatArrayOf(0.14f, 0.5f, 0.86f)

fun pointOnBoard(point: Int) = Offset(GRID[point % 3], GRID[point / 3])

/** The honey-coloured board, with its lines carved in. The points are the game's to draw. */
@Composable
fun BoardArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val line = (side * 0.018f).coerceAtLeast(2.dp.toPx())
        fun slab(inset: Float, brush: Brush) = drawRoundRect(brush, Offset(inset, inset), Size(side - 2 * inset, side - 2 * inset), CornerRadius(side * 0.11f - inset))
        drawRoundRect(Candy.Ink, size = Size(side, side), cornerRadius = CornerRadius(side * 0.11f))
        // A light edge on top and a dark one below make it thick
        slab(line, Brush.verticalGradient(listOf(Color(0xFFFFE9B5), Color(0xFFD98532))))
        slab(line * 2, Brush.verticalGradient(listOf(Color(0xFFFFCF7D), Color(0xFFF9AE52))))

        fun at(point: Int) = pointOnBoard(point) * side
        val carved = side * 0.026f
        val light = Offset(0f, side * 0.008f)
        Beads.LINES.forEach { drawLine(Color(0xFFFFE3AE), at(it[0]) + light, at(it[2]) + light, carved, StrokeCap.Round) }
        Beads.LINES.forEach { drawLine(Color(0xFF8A5229), at(it[0]), at(it[2]), carved, StrokeCap.Round) }
    }
}

/** The game's sign: three beads in a line. Drawn around the centre, [width] wide. */
fun DrawScope.beadTrio(width: Float, colors: List<Color>) {
    val line = width * 0.02f
    val reach = Offset(width * 0.38f, 0f)
    drawLine(Candy.Ink, center - reach, center + reach, width * 0.07f)
    drawLine(Candy.Cream, center - reach, center + reach, width * 0.03f)
    bead(colors[0], center - reach, width * 0.12f, line)
    bead(colors[2], center + reach, width * 0.12f, line)
    bead(colors[1], center, width * 0.18f, line)
}
