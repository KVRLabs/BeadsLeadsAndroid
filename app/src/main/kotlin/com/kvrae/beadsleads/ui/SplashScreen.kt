package com.kvrae.beadsleads.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.game.Player
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val INTRO_MS = 3200
private val Overshoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/** Progress of one step of the intro, at [t] ms */
private fun step(t: Float, from: Int, length: Int, easing: Easing = FastOutSlowInEasing) =
    easing.transform(((t - from) / length).coerceIn(0f, 1f))

/** White rays fading out from the centre */
fun DrawScope.rays(radius: Float, degrees: Float, alpha: Float) = rotate(degrees) {
    val brush = Brush.radialGradient(0.2f to Color.White.copy(alpha = alpha), 0.95f to Color.Transparent, center = center, radius = radius)
    repeat(12) { i -> drawArc(brush, i * 30f, 12f, true, center - Offset(radius, radius), Size(radius * 2, radius * 2)) }
}

/**
 * Three beads drop onto a little board and line up, the winning line draws through them, and the board bursts into
 * the KVR Lab mark with its name under it. A tap skips it.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(INTRO_MS.toFloat(), tween(INTRO_MS, easing = LinearEasing))
        onDone()
    }
    val colors = LocalBeads.current
    val trio = listOf(colors[Player.One], Candy.Yellow, colors[Player.Two])

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Candy.Night)
                val middle = Offset(size.width / 2, size.height * 0.42f)
                drawRect(Brush.radialGradient(listOf(Candy.Yellow.copy(alpha = 0.2f), Color.Transparent), middle, size.maxDimension * 0.4f))
            }
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = stringResource(R.string.skip_intro), onClick = onDone),
        Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Box(Modifier.size(240.dp), Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val t = clock.value
                    val line = 4.dp.toPx()

                    // Act one: the board, the beads, the line
                    val board = step(t, 0, 380, Overshoot)
                    val gone = step(t, 1450, 320)
                    if (gone < 1f) withTransform({
                        val s = (0.6f + 0.4f * board) * (1 - 0.6f * gone)
                        scale(s, s)
                        rotate(-10f * (1 - board) + 25f * gone)
                    }) {
                        val fade = board.coerceIn(0f, 1f) * (1 - gone)
                        val side = size.width * 0.7f
                        fun at(point: Int) = Offset((size.width - side) / 2 + side * (point % 3) / 2, (size.height - side) / 2 + side * (point / 3) / 2)
                        com.kvrae.beadsleads.game.Beads.LINES.forEach { drawLine(Color.White.copy(alpha = 0.25f * fade), at(it[0]), at(it[2]), line, StrokeCap.Round) }
                        repeat(9) { drawCircle(Color.White.copy(alpha = 0.4f * fade), line * 1.6f, at(it)) }
                        val win = step(t, 1080, 280)
                        if (win > 0) drawLine(Candy.Yellow.copy(alpha = fade), at(6), at(6) + (at(2) - at(6)) * win, line * 2.6f, StrokeCap.Round)
                        listOf(6, 4, 2).forEachIndexed { i, point ->
                            val drop = step(t, 250 + i * 220, 380, Easing { it * it })
                            if (drop > 0) bead(trio[i], at(point) - Offset(0f, (1 - drop) * size.height * 0.9f), side * 0.13f * (1 - gone))
                        }
                    }

                    // Act two: the burst
                    val burst = step(t, 1480, 800, CubicBezierEasing(0.15f, 0.7f, 0.3f, 1f))
                    val glow = step(t, 1550, 900)
                    if (glow > 0) rays(size.width * 0.95f, t / 50f, 0.22f * glow)
                    if (burst > 0 && burst < 1) {
                        repeat(12) { i ->
                            val angle = i / 12f * 2 * PI.toFloat() + 0.2f
                            val reach = size.width * (0.55f + (i % 3) * 0.12f) * burst
                            bead(trio[i % 3], center + Offset(cos(angle), sin(angle)) * reach, (6 + (i % 4) * 2).dp.toPx() * (1 - burst), line = 1.5.dp.toPx())
                        }
                        drawCircle(Candy.Yellow.copy(alpha = 1 - burst), size.width * (0.2f + 0.5f * burst), style = Stroke(line * 1.5f))
                    }
                }
                Image(
                    painterResource(R.drawable.kvr_mark),
                    stringResource(R.string.studio),
                    Modifier.size(210.dp).graphicsLayer {
                        val v = step(clock.value, 1450, 750, Overshoot)
                        alpha = (v * 2).coerceIn(0f, 1f)
                        scaleX = 0.3f + 0.7f * v
                        scaleY = scaleX
                    },
                )
            }
            Image(
                painterResource(R.drawable.kvr_word),
                null,
                Modifier.width(210.dp).drawWithContent {
                    clipRect(right = size.width * step(clock.value, 1850, 550)) { this@drawWithContent.drawContent() }
                },
                contentScale = ContentScale.FillWidth,
            )
            Label(
                stringResource(R.string.presents),
                15.sp,
                Modifier.graphicsLayer { alpha = step(clock.value, 2250, 500) },
                Color.White.copy(alpha = 0.7f),
                Fredoka,
                FontWeight.Bold,
            )
        }
    }
}
