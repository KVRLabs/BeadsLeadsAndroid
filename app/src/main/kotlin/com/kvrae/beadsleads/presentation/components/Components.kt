package com.kvrae.beadsleads.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.LocalFeedback
import com.kvrae.beadsleads.presentation.theme.BeadMotion
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalBeads
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import com.kvrae.beadsleads.presentation.theme.Tone
import kotlinx.coroutines.delay

val Outline = 4.dp

// ---------- Text ----------

/** Lines as tall as [height] says in every font: Arabic ones would be much taller on their own */
private fun textStyle(size: TextUnit, height: Float, color: Color, font: FontFamily, weight: FontWeight?, align: TextAlign) = TextStyle(
    color = color,
    fontSize = size,
    fontFamily = font,
    fontWeight = weight,
    textAlign = align,
    lineHeight = size * height,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** On one line, smaller when the words are too long for the place: they differ a lot between languages */
private fun fitting(size: TextUnit) = TextAutoSize.StepBased(minFontSize = minOf(size.value, 9f).sp, maxFontSize = size, stepSize = 0.5.sp)

/** [fit] keeps it on one line and shrinks it to the space there is */
@Composable
fun Label(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Candy.Ink,
    font: FontFamily = LocalFonts.current.display,
    weight: FontWeight? = null,
    align: TextAlign = TextAlign.Start,
    fit: Boolean = false,
) = BasicText(
    text,
    modifier,
    textStyle(size, 1.2f, color, font, weight, align),
    maxLines = if (fit) 1 else Int.MAX_VALUE,
    overflow = TextOverflow.Ellipsis,
    autoSize = if (fit) fitting(size) else null,
)

@Composable
fun Note(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Center, color: Color = Candy.InkSoft) =
    Label(text, 15.sp, modifier, color, LocalFonts.current.text, FontWeight.Medium, align)

/** White letters with a cocoa outline and a hard shadow, like the game's logo */
@Composable
fun InkText(text: String, size: TextUnit, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val fill = textStyle(size, 1.2f, Color.White, LocalFonts.current.display, null, TextAlign.Center)
            .copy(letterSpacing = if (LocalFonts.current.spaced) 0.03.em else 0.sp)
        val line = Stroke(with(LocalDensity.current) { Outline.toPx() * 1.1f }, join = StrokeJoin.Round)
        // The three layers get the same size, as they have the same room
        val fit = fitting(size)
        val outline = fill.copy(color = Candy.Ink, drawStyle = line)
        BasicText(text, Modifier.offset(y = 2.5.dp).clearAndSetSemantics {}, outline, maxLines = 1, autoSize = fit)
        BasicText(text, Modifier.clearAndSetSemantics {}, outline, maxLines = 1, autoSize = fit)
        BasicText(text, style = fill, maxLines = 1, autoSize = fit)
    }
}

// ---------- Candy surfaces ----------

/** Colour fill, top shine, darker lip and a cocoa outline, standing on a hard shadow of [lift] */
fun DrawScope.candySlab(fill: Color, lip: Color, radius: Float, lift: Float) {
    val line = Outline.toPx()
    val ink = CornerRadius(radius)
    drawRoundRect(Candy.Ink, Offset(0f, lift), size, ink)
    drawRoundRect(Candy.Ink, Offset.Zero, size, ink)
    val inner = Rect(line, line, size.width - line, size.height - line)
    val corner = CornerRadius((radius - line).coerceAtLeast(0f))
    clipPath(Path().apply { addRoundRect(RoundRect(inner, corner)) }) {
        val shine = 4.dp.toPx()
        val lipHeight = 5.dp.toPx()
        drawRect(lip)
        drawRoundRect(lerp(fill, Color.White, 0.45f), inner.topLeft, Size(inner.width, inner.height - lipHeight), corner)
        drawRoundRect(fill, inner.topLeft + Offset(0f, shine), Size(inner.width, inner.height - lipHeight - shine), corner)
    }
}

/** Cream card: outline, white inner edge, hard shadow */
fun Modifier.candyCard(radius: Dp = 30.dp, lift: Dp = 7.dp) = drawBehind {
    val line = Outline.toPx()
    val r = radius.toPx()
    drawRoundRect(Candy.Ink, Offset(0f, lift.toPx()), size, CornerRadius(r))
    drawRoundRect(Candy.Ink, cornerRadius = CornerRadius(r))
    drawRoundRect(Color.White, Offset(line, line), Size(size.width - 2 * line, size.height - 2 * line), CornerRadius(r - line))
    val edge = line * 2.1f
    drawRoundRect(
        Brush.verticalGradient(listOf(Candy.Cream, Candy.CreamDark)),
        Offset(edge, edge),
        Size(size.width - 2 * edge, size.height - 2 * edge),
        CornerRadius(r - edge),
    )
}

/** A flat pill or box with the cocoa outline */
fun Modifier.outlined(fill: Color, radius: Dp, line: Dp = Outline, lift: Dp = 0.dp) = drawBehind {
    val l = line.toPx()
    val r = minOf(radius.toPx(), size.minDimension / 2)
    if (lift > 0.dp) drawRoundRect(Candy.Ink, Offset(0f, lift.toPx()), size, CornerRadius(r))
    drawRoundRect(Candy.Ink, cornerRadius = CornerRadius(r))
    drawRoundRect(fill, Offset(l, l), Size(size.width - 2 * l, size.height - 2 * l), CornerRadius(r - l))
}

/** Panel content rises in, one item after the other */
fun Modifier.enter(i: Int) = composed {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(60L + i * 55L)
        shown.animateTo(1f, spring(0.6f, Spring.StiffnessMediumLow))
    }
    graphicsLayer {
        val v = shown.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1 - v) * 14.dp.toPx()
        scaleX = 0.92f + 0.08f * v
        scaleY = scaleX
    }
}

@Composable
private fun InkIcon(icon: ImageVector, size: Dp, light: Boolean) {
    Box {
        if (light) Image(icon, null, Modifier.size(size).offset(y = 2.5.dp), colorFilter = ColorFilter.tint(Candy.Ink))
        Image(icon, null, Modifier.size(size), colorFilter = ColorFilter.tint(if (light) Color.White else Candy.Ink))
    }
}

@Composable
private fun Pressable(tone: Tone, radius: Dp, onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val feedback = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, tween(90), label = "press")
    val lift = 5.dp
    Box(
        modifier
            .padding(bottom = lift)
            .clickable(source, indication = null, role = Role.Button) {
                feedback(Cue.Click)
                onClick()
            }
            .graphicsLayer { translationY = press * 4.dp.toPx() }
            .drawBehind { candySlab(tone.fill, tone.lip, minOf(radius.toPx(), size.minDimension / 2), lift.toPx() - press * 4.dp.toPx()) },
        contentAlignment = Alignment.Center,
    ) { content() }
}

enum class ButtonSize(val height: Dp, val text: TextUnit, val icon: Dp) {
    Large(66.dp, 29.sp, 32.dp),
    Medium(56.dp, 23.sp, 26.dp),
    Small(48.dp, 18.sp, 21.dp),
}

@Composable
fun CandyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Green,
    size: ButtonSize = ButtonSize.Medium,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Pressable(tone, 20.dp, onClick, modifier) {
        Row(
            Modifier.defaultMinSize(minHeight = size.height).padding(horizontal = 18.dp, vertical = 8.dp),
            Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
            Alignment.CenterVertically,
        ) {
            leading?.invoke()
            if (icon != null) InkIcon(icon, size.icon, light = tone != Tone.Cream)
            if (tone == Tone.Cream) Label(text, size.text, align = TextAlign.Center, fit = true) else InkText(text, size.text)
        }
    }
}

@Composable
fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.Cream, size: Dp = 52.dp) {
    Pressable(tone, 99.dp, onClick, modifier.semantics { contentDescription = label }) {
        Box(Modifier.size(size), Alignment.Center) { InkIcon(icon, size * 0.5f, light = tone != Tone.Cream) }
    }
}

/** A cream card with its title on a ribbon across the top edge: every menu panel and dialog */
@Composable
fun CandyPanel(
    title: String, modifier: Modifier = Modifier, tone: Tone = Tone.Yellow, width: Dp = 330.dp,
    /** Kept at the bottom of the card. With one, what is above it scrolls when the card is taller than the room. */
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(0.6f, Spring.StiffnessMedium)) }
    // The ribbon is as tall in every language, and grows with the phone's text size, as does the room under it
    val line = with(LocalDensity.current) { 31.sp.toDp() }
    Box(
        modifier
            .widthIn(max = width)
            .fillMaxWidth()
            .graphicsLayer {
                alpha = shown.value.coerceIn(0f, 1f)
                scaleX = 0.85f + 0.15f * shown.value
                scaleY = scaleX
            }
            .padding(bottom = 7.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.padding(top = 26.dp).fillMaxWidth().candyCard().padding(start = 22.dp, end = 22.dp, top = line + 11.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (footer == null) content()
            else {
                val scroll = rememberScrollState()
                Column(
                    Modifier.weight(1f, fill = false).fadingEdges(scroll).verticalScroll(scroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
                footer()
            }
        }
        Box(
            Modifier
                .height(line + 20.dp)
                .drawBehind { candySlab(tone.fill, tone.lip, 18.dp.toPx(), 5.dp.toPx()) }
                .padding(horizontal = 22.dp)
                .wrapContentHeight(unbounded = true)
                .semantics { heading() },
        ) { InkText(title, 26.sp) }
    }
}

/** What scrolls fades out at an edge where there is more, so a cut-off row reads as "keep going" */
private fun Modifier.fadingEdges(scroll: ScrollState, edge: Dp = 28.dp) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val e = edge.toPx()
        if (scroll.canScrollBackward) drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = e), blendMode = BlendMode.DstIn)
        if (scroll.canScrollForward) drawRect(Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = size.height - e, endY = size.height), blendMode = BlendMode.DstIn)
    }

// ---------- Beads ----------

/**
 * Glossy candy bead: shine, body shading, cocoa outline and a small drop shadow. With a [mark], player one's ring or
 * player two's cross; with a [motion], what moves inside at [time].
 */
fun DrawScope.bead(
    color: Color, center: Offset = this.center, radius: Float = size.minDimension / 2, line: Float = Outline.toPx(), mark: Player? = null,
    motion: BeadMotion? = null, time: Float = 0f,
) {
    // A gradient needs a radius: beads shrinking away in an animation get here with none
    if (radius <= line) return
    drawCircle(Candy.Ink.copy(alpha = 0.35f), radius, center + Offset(0f, radius * 0.13f))
    drawCircle(Candy.Ink, radius, center)
    val r = radius - line
    drawCircle(
        Brush.radialGradient(
            0f to lerp(color, Color.White, 0.38f),
            0.5f to color,
            1f to lerp(color, Color.Black, 0.3f),
            center = center + Offset(-r * 0.12f, -r * 0.35f),
            radius = r * 1.55f,
        ),
        r,
        center,
    )
    if (motion != null) beadMotion(motion, color, center, r, time)
    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.19f, center + Offset(-r * 0.36f, -r * 0.46f))
    if (mark == null) return
    // White on a wider dark line, so it shows on every color
    listOf(Candy.Ink to 0.36f, Color.White to 0.18f).forEach { (ink, width) ->
        if (mark == Player.One) drawCircle(ink, r * 0.42f, center, style = Stroke(r * width))
        else {
            val arm = r * 0.36f
            drawLine(ink, center - Offset(arm, arm), center + Offset(arm, arm), r * width, StrokeCap.Round)
            drawLine(ink, center + Offset(-arm, arm), center + Offset(arm, -arm), r * width, StrokeCap.Round)
        }
    }
}

@Composable
fun BeadDot(player: Player, size: Dp, modifier: Modifier = Modifier, marked: Boolean = LocalBeads.current.marks) {
    val beads = LocalBeads.current
    val time = lookTime(beads.motion != null)
    Canvas(modifier.size(size)) {
        bead(beads[player], line = minOf(Outline.toPx(), this.size.minDimension * 0.11f), mark = player.takeIf { marked }, motion = beads.motion, time = time.value)
    }
}

/** CPU level as dots: one filled per step */
@Composable
fun LevelDots(level: Level) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Level.entries.forEach {
            Box(Modifier.size(13.dp).outlined(if (it <= level) Color.White else Candy.InkSoft, 99.dp, 3.dp))
        }
    }
}

private val Level.text get() = when (this) {
    Level.Easy -> R.string.easy_text
    Level.Normal -> R.string.normal_text
    Level.Hard -> R.string.hard_text
}
private val Level.tone get() = when (this) {
    Level.Easy -> Tone.Green
    Level.Normal -> Tone.Yellow
    Level.Hard -> Tone.Red
}

/** A button for each CPU level, with what it plays like */
@Composable
fun LevelButtons(arcade: Boolean, onPick: (Level) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Level.entries.forEachIndexed { i, level ->
        Column(Modifier.enter(i + 1), Arrangement.spacedBy(4.dp)) {
            CandyButton(stringResource(level.title), { onPick(level) }, Modifier.fillMaxWidth(), level.tone) { LevelDots(level) }
            // With powers there are too many positions to know
            Note(stringResource(if (arcade && level == Level.Hard) R.string.hard_arcade_text else level.text), Modifier.fillMaxWidth())
        }
    }
}

// ---------- Backgrounds ----------

/** White rays fading out from the centre */
fun DrawScope.rays(radius: Float, degrees: Float, alpha: Float) = rotate(degrees) {
    val brush = Brush.radialGradient(0.2f to Color.White.copy(alpha = alpha), 0.95f to Color.Transparent, center = center, radius = radius)
    repeat(12) { i -> drawArc(brush, i * 30f, 12f, true, center - Offset(radius, radius), Size(radius * 2, radius * 2)) }
}

private class Drifter(val x: Float, val y: Float, val size: Int, val player: Player, val ms: Int, val dx: Int, val dy: Int)

private val DRIFTERS = listOf(
    Drifter(0.08f, 0.14f, 38, Player.One, 13_000, 26, 38),
    Drifter(0.84f, 0.09f, 30, Player.Two, 11_000, -24, 44),
    Drifter(0.88f, 0.62f, 44, Player.One, 15_000, -30, -36),
    Drifter(0.04f, 0.72f, 32, Player.Two, 12_000, 32, -26),
    Drifter(0.48f, 0.93f, 24, Player.One, 10_000, 20, -42),
)

/** A full-screen scene, and a few beads drifting over it in the menus */
@Composable
fun Backdrop(scene: Scene, beads: Boolean = false) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Scenery(scene, Modifier.fillMaxSize())
        if (beads) {
            // Still in previews and rendered screenshots, where a bead caught mid-drift is cut off
            val still = LocalInspectionMode.current
            val drift = rememberInfiniteTransition(label = "drift")
            DRIFTERS.forEach { b ->
                val t by drift.animateFloat(0f, 1f, infiniteRepeatable(tween(b.ms), RepeatMode.Reverse), label = "bead")
                BeadDot(
                    b.player,
                    b.size.dp,
                    Modifier.offset(maxWidth * b.x, maxHeight * b.y).graphicsLayer {
                        alpha = 0.7f
                        if (!still) {
                            translationX = t * b.dx.dp.toPx()
                            translationY = t * b.dy.dp.toPx()
                        }
                    },
                    marked = false,
                )
            }
        }
    }
}

val Dim = Color(0x80_3B2314)

/** A dimmed screen with a card on it, which takes every touch */
@Composable
fun Overlay(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Dim).clickable(remember { MutableInteractionSource() }, null) {}) {
        ScrollCentered { content() }
    }
}

@Composable
fun VSpace(height: Dp) = Spacer(Modifier.height(height))
