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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BoardStyle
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
    Ocean(listOf(Color(0xFFE2F8FF), Color(0xFFA5E1F5)), listOf(Color(0xFF6CCBEA), Color(0xFF41AEDB), Color(0xFF2A8DC4)), Color.White, true),
    Night(listOf(Color(0xFF3A3F86), Color(0xFF1B2154)), listOf(Color(0xFF2C3278), Color(0xFF232866), Color(0xFF1A1D50)), Color(0xFFFFE9A0), false),
    Volcano(listOf(Color(0xFF4A1B3A), Color(0xFFB53A3A), Color(0xFFF2843F)), listOf(Color(0xFF7C2C3C), Color(0xFF5B1F35), Color(0xFF3E152B)), Color(0xFFFFC35A), false),
    Aurora(listOf(Color(0xFF16204F), Color(0xFF1E5C82), Color(0xFF4CC3A4)), listOf(Color(0xFFB9D9EE), Color(0xFF93C1E0), Color(0xFF6FA4CC)), Color.White, false),
    Fireflies(listOf(Color(0xFF0E2A2A), Color(0xFF1C4A3A), Color(0xFF3D6B3F)), listOf(Color(0xFF1F4D33), Color(0xFF173D29), Color(0xFF0F2E1F)), Color(0xFFCFF27A), false),
    Starfall(listOf(Color(0xFF0B0F3A), Color(0xFF2A1B6B), Color(0xFF6B3A9E)), listOf(Color(0xFF3A2A7A), Color(0xFF2B1F63), Color(0xFF1C1449)), Color.White, false),
}

/** Moves: see sceneMotion */
val Scene.animated get() = this == Scene.Fireflies || this == Scene.Starfall

/** One colour to tell a scene by */
val Scene.swatch get() = hills.first()

val Background.scene get() = when (this) {
    Background.Sand -> Scene.Sand
    Background.Garden -> Scene.Garden
    Background.Ocean -> Scene.Ocean
    Background.Night -> Scene.Night
    Background.Volcano -> Scene.Volcano
    Background.Aurora -> Scene.Aurora
    Background.Fireflies -> Scene.Fireflies
    Background.Starfall -> Scene.Starfall
}

@Composable
fun Scenery(scene: Scene, modifier: Modifier = Modifier) {
    val time = lookTime(scene.animated)
    Spacer(
        modifier.drawWithCache {
            val art = SceneryArt(scene, size)
            onDrawBehind {
                with(art) { draw() }
                if (scene.animated) sceneMotion(scene == Scene.Fireflies, time.value)
            }
        },
    )
}

/** A scene worked out once for a size, to draw again and again */
internal class SceneryArt(private val scene: Scene, size: Size) {
    private val sky = Brush.verticalGradient(scene.sky, 0f, size.height)
    private val sun = Offset(size.width / 2, size.height * 0.26f)
    private val glow = Brush.radialGradient(listOf(Color.White.copy(alpha = if (scene in DARK) 0.14f else 0.55f), Color.Transparent), sun, size.maxDimension * 0.5f)
    private val hills = scene.hills.mapIndexed { i, color -> hill(size, 0.70f + i * 0.1f, 0.035f, 1.1f + i * 0.35f, 0.6f + i * 2.1f) to color }

    /** The same places every time, so nothing jumps when the screen is drawn again */
    private val bits = Random(7).let { random ->
        List(26) { Triple(Offset(random.nextFloat() * size.width, random.nextFloat() * size.height), 0.6f + random.nextFloat() * 0.8f, random.nextFloat() * 360) }
    }

    fun DrawScope.draw() {
        drawRect(sky)
        drawRect(glow)
        if (scene == Scene.Sunset) rays(sun, size.maxDimension * 0.75f)
        hills.forEach { (path, color) -> drawPath(path, color) }
        bits.forEach { (at, scale, turn) -> bit(scene, at, scale, turn) }
    }
}

/** Skies the sun would look wrong in */
private val DARK = setOf(Scene.Night, Scene.Volcano, Scene.Aurora, Scene.Fireflies, Scene.Starfall)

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

/** Sparkles at sunset, bubbles in the ocean, stars at night and in the aurora, sparks at the volcano, pebbles on the sand, sprigs of two leaves in the garden */
private fun DrawScope.bit(scene: Scene, at: Offset, scale: Float, turn: Float) {
    val r = 4.dp.toPx() * scale
    when (scene) {
        Scene.Sunset -> drawCircle(scene.scatter.copy(alpha = 0.4f), r * 0.7f, at)
        Scene.Ocean -> drawCircle(scene.scatter.copy(alpha = 0.6f), r, at, style = Stroke(1.5.dp.toPx()))
        Scene.Night, Scene.Volcano, Scene.Aurora, Scene.Fireflies, Scene.Starfall -> drawCircle(scene.scatter.copy(alpha = 0.75f), r * 0.45f, at)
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

class BoardColors(val shine: Color, val shade: Color, val face: Color, val faceEnd: Color, val carvedLight: Color, val carved: Color)

private val Honey = BoardColors(Color(0xFFFFE9B5), Color(0xFFD98532), Color(0xFFFFCF7D), Color(0xFFF9AE52), Color(0xFFFFE3AE), Color(0xFF8A5229))
private val Walnut = BoardColors(Color(0xFFD9A77C), Color(0xFF7A4A2B), Color(0xFFB9825A), Color(0xFF9C6641), Color(0xFFD3A27A), Color(0xFF5E3720))
private val Ice = BoardColors(Color(0xFFFFFFFF), Color(0xFF8DBFDD), Color(0xFFE6F6FF), Color(0xFFBFE3F7), Color(0xFFFFFFFF), Color(0xFF5E8FB3))
private val Rose = BoardColors(Color(0xFFFFE3EA), Color(0xFFC9607F), Color(0xFFFFBFCF), Color(0xFFF595AE), Color(0xFFFFDCE5), Color(0xFF96405B))
private val Mint = BoardColors(Color(0xFFE0FFF1), Color(0xFF4FA98A), Color(0xFFB5F0D6), Color(0xFF85D9B8), Color(0xFFDDFBEE), Color(0xFF2F7A62))
private val Lilac = BoardColors(Color(0xFFF1E7FF), Color(0xFF8A6AC2), Color(0xFFD9C4FA), Color(0xFFBB9EEB), Color(0xFFEBDDFF), Color(0xFF604592))
private val Neon = BoardColors(Color(0xFF5B4C9E), Color(0xFF130C2E), Color(0xFF2A1F5C), Color(0xFF160F38), Color(0xFF3A2D78), Color(0xFF0B0720))
private val Crystal = BoardColors(Color(0xFFFFFFFF), Color(0xFF9F8FD9), Color(0xFFEAF2FF), Color(0xFFC9D2FA), Color(0xFFFFFFFF), Color(0xFF6E6AB8))

val BoardStyle.colors get() = when (this) {
    BoardStyle.Honey -> Honey
    BoardStyle.Walnut -> Walnut
    BoardStyle.Ice -> Ice
    BoardStyle.Rose -> Rose
    BoardStyle.Mint -> Mint
    BoardStyle.Lilac -> Lilac
    BoardStyle.Neon -> Neon
    BoardStyle.Crystal -> Crystal
}

val BoardStyle.animated get() = this == BoardStyle.Neon || this == BoardStyle.Crystal

/** The board, with its lines carved in. The points are the game's to draw. */
@Composable
fun BoardArt(style: BoardStyle, modifier: Modifier = Modifier) {
    val time = lookTime(style.animated)
    Canvas(modifier) { board(style, size.minDimension, time.value) }
}

fun DrawScope.board(style: BoardStyle, side: Float, time: Float = 0f) {
    val colors = style.colors
    val line = (side * 0.018f).coerceAtLeast(2.dp.toPx())
    fun slab(inset: Float, brush: Brush) = drawRoundRect(brush, Offset(inset, inset), Size(side - 2 * inset, side - 2 * inset), CornerRadius(side * 0.11f - inset))
    drawRoundRect(Candy.Ink, size = Size(side, side), cornerRadius = CornerRadius(side * 0.11f))
    // A light edge on top and a dark one below make it thick
    slab(line, Brush.verticalGradient(listOf(colors.shine, colors.shade)))
    slab(line * 2, Brush.verticalGradient(listOf(colors.face, colors.faceEnd)))

    fun at(point: Int) = pointOnBoard(point) * side
    val carved = side * 0.026f
    val light = Offset(0f, side * 0.008f)
    Beads.LINES.forEach { drawLine(colors.carvedLight, at(it[0]) + light, at(it[2]) + light, carved, StrokeCap.Round) }
    Beads.LINES.forEach { drawLine(colors.carved, at(it[0]), at(it[2]), carved, StrokeCap.Round) }
    if (style.animated) clipRect(line * 2, line * 2, side - line * 2, side - line * 2) {
        boardMotion(style == BoardStyle.Neon, side, Beads.LINES.map { at(it[0]) to at(it[2]) }, time)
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
