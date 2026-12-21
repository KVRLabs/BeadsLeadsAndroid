package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.domain.game.Result
import com.kvrae.beadsleads.domain.game.ownerOf
import com.kvrae.beadsleads.presentation.components.lookTime
import com.kvrae.beadsleads.presentation.components.BoardArt
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.bead
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.LocalFeedback
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalBeads
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/** A bead under the finger: where its centre is, and the point it would land on */
private data class Held(val bead: Int, val at: Offset, val target: Int?)

/** Places content centred on a point of the stage, wherever its own size puts its edges */
internal fun Modifier.centredOn(at: () -> Offset) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(0, 0) {
        val p = at()
        placeable.place((p.x - placeable.width / 2).roundToInt(), (p.y - placeable.height / 2).roundToInt())
    }
}

/** The beads, the board and the trays. [guided]: something else says what to do, so no player cards or tips. */
@Composable
internal fun Board(state: GameState, clock: StateFlow<Int?>, send: (GameIntent) -> Unit, stage: Stage, guided: Boolean = false) {
    val match = state.match
    val now by rememberUpdatedState(state)
    val feedback = LocalFeedback.current
    val direction = LocalLayoutDirection.current
    var held by remember { mutableStateOf<Held?>(null) }
    var picked by remember { mutableStateOf<Int?>(null) }
    /** The bead to shake after a wrong move; the count replays it for the same bead */
    var wrong by remember { mutableStateOf<Int?>(null) }
    var wrongCount by remember { mutableIntStateOf(0) }
    /** The power picked for this move */
    var power by remember { mutableStateOf<Power?>(null) }
    var notice by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(match, state.paused) {
        held = null
        picked = null
        power = null
    }
    LaunchedEffect(match.moves, state.timeUp) {
        notice = null
        delay(match.bannerTime.toLong())
        notice = if (state.timeUp) R.string.time_up else match.last?.power?.done
    }
    LaunchedEffect(notice, wrongCount) {
        if (notice == null) return@LaunchedEffect
        delay(1800)
        notice = null
    }

    fun mine(bead: Int) = now.canPlay && now.match.mayPlay(ownerOf(bead)) && !(now.match.mode == Mode.VsCpu && ownerOf(bead) == Player.Two)
    fun refuse(bead: Int) {
        wrong = bead
        wrongCount++
        feedback(Cue.Fail)
    }
    /** False, with the reason, for a bead that has nowhere to go */
    fun canPick(bead: Int): Boolean {
        val match = now.match
        if (match.movesOf(bead, power).isNotEmpty() || now.hint?.bead == bead) return true
        refuse(bead)
        notice = when {
            bead == match.arcade?.frozen -> R.string.frozen_hint
            power != null -> R.string.power_no_use
            match.beads.isPlacing(ownerOf(bead)) -> R.string.place_first
            else -> R.string.stuck_hint
        }
        return false
    }
    /** With the power picked, or as the hint shows it */
    fun moveTo(bead: Int, point: Int) = listOfNotNull(Move(bead, point, power), now.hint?.takeIf { it.bead == bead && it.to == point }).firstOrNull(now.match::canPlay)
    fun drop(bead: Int, point: Int?) {
        picked = null
        val move = point?.let { moveTo(bead, it) }
        if (move != null) send(GameIntent.Play(move))
        else {
            val with = power
            if (point != null && now.match.isClosed(point)) notice = R.string.fair_start_notice
            else if (point != null && with != null && now.match.finishesLine(Move(bead, point, with))) notice = R.string.power_no_line
            refuse(bead)
        }
    }

    fun pickPower(wanted: Power) {
        val match = now.match
        val turn = match.turn ?: return
        picked = null
        if (power == wanted) {
            power = null
            return
        }
        notice = if (!match.mayUse(wanted, turn)) R.string.power_used else if (match.allMoves(turn).none { it.power == wanted }) R.string.power_no_use else null
        if (notice == null) power = wanted else feedback(Cue.Fail)
    }
    fun canFreeze(bead: Int) = power == Power.Freeze && now.canPlay && ownerOf(bead) != now.match.turn
    fun freeze(bead: Int) {
        val move = Move(bead, now.match.beads[bead], Power.Freeze)
        if (now.match.canPlay(move)) send(GameIntent.Play(move))
        else {
            refuse(bead)
            notice = R.string.freeze_refused
        }
    }

    val inHand = held?.bead ?: picked
    val open = if (inHand == null) emptyList() else match.movesOf(inHand, power).map { it.to }

    /** A white ring: it can be picked, frozen or swapped with */
    fun isReady(bead: Int) = state.canPlay && when {
        power == Power.Freeze -> match.canPlay(Move(bead, match.beads[bead], Power.Freeze))
        // With a bead in hand the open points show the way, but a swap goes to a bead
        inHand != null -> power == Power.Swap && match.beads[bead] in open
        else -> match.movesOf(bead, power).isNotEmpty()
    }

    // The stage is in pixels from the left, so nothing on it mirrors; only the words on it read their own way
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Box(
        Modifier.fillMaxSize().pointerInput(stage) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (!now.canPlay) return@awaitEachGesture
                val moves = now.match.moves
                val bead = (0..5).minBy { (stage.rest(now.match.beads, it) - down.position).getDistance() }
                    .takeIf { (stage.rest(now.match.beads, it) - down.position).getDistance() < stage.bead * 0.75f && (mine(it) || canFreeze(it)) }
                if (bead == null) {
                    val point = stage.pointAt(down.position)
                    val waiting = picked
                    if (waiting != null && point != null) drop(waiting, point) else picked = null
                    return@awaitEachGesture
                }
                if (canFreeze(bead)) {
                    freeze(bead)
                    return@awaitEachGesture
                }
                // One of their own instead: back to a normal move
                if (power == Power.Freeze) power = null
                if (!canPick(bead)) {
                    picked = null
                    return@awaitEachGesture
                }
                val grip = stage.rest(now.match.beads, bead) - down.position
                var moving = false
                val finished = drag(down.id) { change ->
                    // The timer may have played while the finger was down
                    if (now.match.moves != moves || !now.canPlay) return@drag
                    moving = moving || (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                    if (moving) {
                        val at = change.position + grip
                        held = Held(bead, at, stage.pointAt(at)?.takeIf { moveTo(bead, it) != null })
                    }
                    change.consume()
                }
                val last = held
                held = null
                if (!finished || now.match.moves != moves || !now.canPlay) return@awaitEachGesture
                if (moving && last != null) drop(bead, stage.pointAt(last.at)) else picked = if (picked == bead) null else bead
            }
        },
    ) {
        if (!guided) Player.entries.forEach { PlayerCard(it, state, clock, stage, direction) }

        // Tray holes and the board
        val boardSize = with(LocalDensity.current) { stage.board.width.toDp() }
        Canvas(Modifier.fillMaxSize()) {
            Player.entries.forEach { player ->
                stage.tray(player).forEach { at ->
                    val r = stage.bead * 0.57f
                    drawCircle(Color.White.copy(alpha = 0.35f), r, at + Offset(0f, 1.5.dp.toPx()))
                    drawCircle(Candy.Ink.copy(alpha = 0.45f), r, at)
                    drawCircle(Candy.Ink.copy(alpha = 0.25f), r * 0.94f, at + Offset(0f, r * 0.08f))
                }
            }
            drawRoundRect(
                Candy.Ink.copy(alpha = 0.3f),
                stage.board.topLeft + Offset(0f, 10.dp.toPx()),
                stage.board.size,
                CornerRadius(stage.board.width * 0.11f),
            )
        }
        BoardArt(state.settings.board, Modifier.offset { stage.board.topLeft.round() }.size(boardSize))

        Player.entries.forEach { player -> Powers(player, state, stage, power, ::pickPower) }

        Points(stage, open, held?.target, state.hint)
        Beads.POINTS.forEach { point ->
            if (point in open) {
                val name = stringResource(R.string.a11y_point, point + 1)
                Box(
                    Modifier.centredOn { stage.point(point) }.size(48.dp).semantics {
                        contentDescription = name
                        onClick {
                            picked?.let { drop(it, point) }
                            true
                        }
                    },
                )
            }
        }

        LandingRing(state, stage)
        repeat(6) { bead ->
            val name = stringResource(R.string.a11y_bead, state.nameOf(ownerOf(bead)), bead % 3 + 1)
            val spot = match.beads[bead]
            val where = if (spot == Beads.TRAY) stringResource(R.string.a11y_in_tray) else stringResource(R.string.a11y_on_point, spot + 1)
            BeadPiece(
                bead, state, stage, held?.takeIf { it.bead == bead }?.at, picked == bead, if (wrong == bead) wrongCount else 0,
                ready = isReady(bead),
                Modifier.semantics {
                    contentDescription = name
                    stateDescription = where
                    selected = picked == bead
                    onClick {
                        if (canFreeze(bead)) freeze(bead) else if (mine(bead) && canPick(bead)) picked = if (picked == bead) null else bead
                        true
                    }
                },
            )
        }
        (match.result as? Result.Win)?.let { win ->
            WinningLine(stage, win.line)
            if (state.review == null && (match.mode == Mode.VsPlayer || win.winner == Player.One)) Confetti(stage, LocalBeads.current[win.winner])
        }

        PowerEffect(state, stage)

        // The first drop, then each player's first slide
        val tip = notice ?: (power ?: state.hint?.power)?.prompt?.takeIf { state.canPlay } ?: when {
            guided || !state.canPlay || state.hint != null -> null
            match.isClosed(Beads.CENTER) -> R.string.fair_start_hint
            match.moves == 0 -> R.string.drag_hint
            match.moves in 6..7 -> if (match.isArcade) R.string.arcade_hint else R.string.slide_hint
            else -> null
        }
        if (tip != null) key(tip, wrongCount) {
            Box(Modifier.centredOn { Offset(stage.board.center.x, stage.board.bottom) }.zIndex(3f)) {
                Box(Modifier.enter(0).outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Label(stringResource(tip), 15.sp, font = LocalFonts.current.text, weight = FontWeight.Bold)
                    }
                }
            }
        }
    } }
}

/** The sizes of a point next to a bead: closed, and open for one to land on */
private const val CLOSED = 0.3f
private const val OPEN = 0.92f

/** The nine points. Those the bead in hand can reach open up, the one under it lights up, and a hint pulses. */
@Composable
private fun Points(stage: Stage, open: List<Int>, target: Int?, hint: Move?) {
    val pulse = rememberInfiniteTransition(label = "hint")
    val beat by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "beat")
    val sizes = Beads.POINTS.map { point ->
        animateFloatAsState(if (point == target) 1.12f else if (point in open || point == hint?.to) OPEN else CLOSED, tween(150), label = "point")
    }
    Canvas(Modifier.fillMaxSize()) {
        Beads.POINTS.forEach { point ->
            val at = stage.point(point)
            val r = stage.bead / 2 * sizes[point].value
            val line = 4.dp.toPx()
            when {
                point == target || point == hint?.to -> {
                    val grow = if (point == hint?.to) 1 + beat * 0.15f else 1f
                    drawCircle(Candy.Ink, r * grow, at)
                    drawCircle(Candy.Yellow, r * grow - line, at)
                }
                else -> {
                    // The dot and the ring fade into each other, so the dot is never seen large as a point closes
                    val opened = ((sizes[point].value - CLOSED) / (OPEN - CLOSED)).coerceIn(0f, 1f)
                    if (opened < 1) drawCircle(Candy.Ink.copy(alpha = 1 - opened), stage.bead / 2 * CLOSED, at)
                    if (opened > 0) {
                        drawCircle(Color.White.copy(alpha = 0.55f * opened), r, at)
                        drawCircle(Candy.Ink.copy(alpha = 0.6f * opened), r - line / 2, at, style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(line * 2, line * 1.6f))))
                    }
                }
            }
        }
    }
}

@Composable
private fun BeadPiece(bead: Int, state: GameState, stage: Stage, heldAt: Offset?, picked: Boolean, wrong: Int, ready: Boolean, modifier: Modifier) {
    val match = state.match
    val rest = stage.rest(match.beads, bead)
    val place = remember(stage) { Animatable(rest, Offset.VectorConverter) }
    val settled = remember { arrayOf(rest) }
    LaunchedEffect(stage, rest, heldAt) {
        val moved = settled[0] != rest
        settled[0] = rest
        if (moved && heldAt == null) delay(match.strikeDelay.toLong())
        if (heldAt != null) place.snapTo(heldAt) else place.animateTo(rest, spring(0.65f, 420f))
    }

    val squash = remember { Animatable(0f) }
    val landed = match.last?.bead == bead
    LaunchedEffect(match.moves, landed) {
        // The next move may come before this one's bounce is over: it must not leave the bead flat
        if (!landed) {
            squash.animateTo(0f, tween(120))
            return@LaunchedEffect
        }
        // A CPU bead lands after its flight
        if (match.mode == Mode.VsCpu && bead > 2) delay(200L)
        delay(match.strikeDelay.toLong())
        squash.snapTo(1f)
        squash.animateTo(0f, keyframes {
            durationMillis = 420
            -0.7f at 150
            0.35f at 280
        })
    }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wrong) {
        if (wrong > 0) shake.animateTo(0f, keyframes {
            durationMillis = 360
            -1f at 70
            1f at 145
            -0.6f at 215
            0.6f at 290
        }) else shake.animateTo(0f, tween(120))
    }
    val win = match.result as? Result.Win
    val wins = win != null && win.winner == ownerOf(bead)
    val beat by rememberInfiniteTransition(label = "win").animateFloat(0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "beat")
    val grow by animateFloatAsState(if (heldAt != null) 1.25f else if (picked) 1.1f else 1f, spring(0.5f, 600f), label = "grow")
    val fade by animateFloatAsState(if (match.isOver && !wins) 0.6f else 1f, label = "fade")
    val color = LocalBeads.current[ownerOf(bead)]
    val marks = LocalBeads.current.marks
    val motion = LocalBeads.current.motion
    val time = lookTime(motion != null)
    val ring by animateFloatAsState(if (ready) 1f else 0f, tween(220), label = "ready")
    val hinted = state.hint?.let { it.bead == bead || it.power == Power.Swap && it.to == match.beads[bead] } == true
    val ice by animateFloatAsState(if (match.arcade?.frozen == bead) 1f else 0f, tween(300, match.strikeDelay), label = "ice")
    val flake = rememberVectorPainter(Icons.Rounded.AcUnit)

    Canvas(
        Modifier
            .zIndex(if (heldAt != null) 2f else 1f)
            .centredOn { heldAt ?: place.value }
            .size(with(LocalDensity.current) { stage.bead.toDp() })
            // After the place and the size: before them, a screen reader finds an empty bead in the corner
            .then(modifier)
            .graphicsLayer {
                val s = squash.value
                val scale = grow * if (wins) 1 + 0.12f * beat else 1f
                scaleX = scale * (1 + 0.2f * s)
                scaleY = scale * (1 - 0.15f * s)
                translationX = shake.value * 7.dp.toPx()
                alpha = fade
            },
    ) {
        // It can move: a white ring with a dark edge, seen on every board
        if (ring > 0 && !hinted) {
            val reach = size.minDimension / 2 + (2.5f + 2.5f * beat).dp.toPx() * ring
            drawCircle(Candy.Ink, reach + 2.dp.toPx() * ring, alpha = ring)
            drawCircle(Color.White, reach, alpha = ring)
        }
        if (picked || hinted) drawCircle(Candy.Yellow, size.minDimension / 2 + (if (hinted) 4 + 4 * beat else 6f).dp.toPx())
        bead(color, mark = ownerOf(bead).takeIf { marks && ice == 0f }, motion = motion, time = time.value)
        if (ice > 0) {
            drawCircle(Color(0xFFBFE9FF), size.minDimension / 2 - 4.dp.toPx(), alpha = 0.8f * ice)
            val side = size.minDimension * 0.66f
            translate((size.width - side) / 2, (size.height - side) / 2) {
                with(flake) { draw(Size(side, side), ice, ColorFilter.tint(Color(0xFF1C5FA8))) }
            }
        }
    }
}
