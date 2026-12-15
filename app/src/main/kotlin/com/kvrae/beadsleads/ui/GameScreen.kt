package com.kvrae.beadsleads.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kvrae.beadsleads.Cue
import com.kvrae.beadsleads.GameViewModel
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.UiState
import com.kvrae.beadsleads.game.Beads
import com.kvrae.beadsleads.game.Mode
import com.kvrae.beadsleads.game.Move
import com.kvrae.beadsleads.game.Player
import com.kvrae.beadsleads.game.Result
import com.kvrae.beadsleads.game.ownerOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** A bead under the finger: where its centre is, and the point it would land on */
private data class Held(val bead: Int, val at: Offset, val target: Int?)

@Composable
private fun UiState.nameOf(player: Player) = stringResource(
    when {
        match.mode == Mode.VsCpu -> if (player == Player.One) R.string.you else R.string.cpu
        player == Player.One -> R.string.player_1
        else -> R.string.player_2
    },
)

@Composable
fun GameScreen(state: UiState, vm: GameViewModel) {
    val match = state.match
    Box {
        Backdrop(state.settings.background.image)
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                RoundButton(Icons.Rounded.Pause, stringResource(R.string.pause), { vm.setPaused(true) })
                Row(
                    Modifier.outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 18.dp, vertical = 10.dp),
                    Arrangement.spacedBy(8.dp),
                    Alignment.CenterVertically,
                ) {
                    if (match.mode == Mode.VsCpu) {
                        LevelDots(match.level)
                        Label(stringResource(match.level.title), 18.sp)
                    } else Label(stringResource(R.string.vs_player), 18.sp)
                }
                if (match.mode == Mode.VsCpu) {
                    RoundButton(Icons.Rounded.Lightbulb, stringResource(R.string.hint), vm::showHint, tone = Tone.Yellow)
                } else {
                    val on = state.settings.sound
                    RoundButton(
                        if (on) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        stringResource(R.string.sound),
                        { vm.change(state.settings.copy(sound = !on)) },
                    )
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp)) {
                val density = LocalDensity.current.density
                val stage = remember(constraints, density) {
                    Stage(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), density)
                }
                Board(state, vm, stage)
            }
        }
        if (state.paused) PauseMenu(vm)
        if (state.resultShown) ResultCard(state, vm)
    }
}

/** Places content centred on a point of the stage, wherever its own size puts its edges */
private fun Modifier.centredOn(at: () -> Offset) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(0, 0) {
        val p = at()
        placeable.place((p.x - placeable.width / 2).roundToInt(), (p.y - placeable.height / 2).roundToInt())
    }
}

@Composable
private fun Board(state: UiState, vm: GameViewModel, stage: Stage) {
    val match = state.match
    val now by rememberUpdatedState(state)
    var held by remember { mutableStateOf<Held?>(null) }
    var picked by remember { mutableStateOf<Int?>(null) }
    /** The bead to shake after a wrong move; the count replays it for the same bead */
    var wrong by remember { mutableStateOf<Int?>(null) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(match, state.paused) {
        held = null
        picked = null
    }
    LaunchedEffect(match.moves, state.timeUp) { notice = if (state.timeUp) R.string.time_up else null }
    LaunchedEffect(notice, wrongCount) {
        if (notice == null) return@LaunchedEffect
        delay(1800)
        notice = null
    }

    fun mine(bead: Int) = now.canPlay && now.match.mayPlay(ownerOf(bead)) && !(now.match.mode == Mode.VsCpu && ownerOf(bead) == Player.Two)
    fun refuse(bead: Int) {
        wrong = bead
        wrongCount++
        vm.cue(Cue.Fail)
    }
    /** False, with the reason, for a bead that has nowhere to go */
    fun canPick(bead: Int): Boolean {
        val beads = now.match.beads
        if (beads.movesOf(bead).isNotEmpty()) return true
        refuse(bead)
        notice = if (beads.isPlacing(ownerOf(bead))) R.string.place_first else R.string.stuck_hint
        return false
    }
    fun drop(bead: Int, point: Int?) {
        picked = null
        val move = point?.let { Move(bead, it) }
        if (move != null && now.match.canPlay(move)) vm.play(move) else refuse(bead)
    }

    val inHand = held?.bead ?: picked
    val open = if (inHand == null) emptyList() else match.beads.movesOf(inHand).map { it.to }

    Box(
        Modifier.fillMaxSize().pointerInput(stage) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (!now.canPlay) return@awaitEachGesture
                val moves = now.match.moves
                val bead = (0..5).minBy { (stage.rest(now.match.beads, it) - down.position).getDistance() }
                    .takeIf { (stage.rest(now.match.beads, it) - down.position).getDistance() < stage.bead * 0.75f && mine(it) }
                if (bead == null) {
                    val point = stage.pointAt(down.position)
                    val waiting = picked
                    if (waiting != null && point != null) drop(waiting, point) else picked = null
                    return@awaitEachGesture
                }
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
                        held = Held(bead, at, stage.pointAt(at)?.takeIf { now.match.beads.canMove(Move(bead, it)) })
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
        Player.entries.forEach { PlayerCard(it, state, vm, stage) }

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
                androidx.compose.ui.geometry.CornerRadius(stage.board.width * 0.08f),
            )
        }
        Image(painterResource(R.drawable.board), null, Modifier.offset { stage.board.topLeft.round() }.size(boardSize))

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
                Modifier.semantics {
                    contentDescription = name
                    stateDescription = where
                    selected = picked == bead
                    onClick {
                        if (mine(bead) && canPick(bead)) picked = if (picked == bead) null else bead
                        true
                    }
                },
            )
        }
        (match.result as? Result.Win)?.let { win ->
            WinningLine(stage, win.line)
            if (match.mode == Mode.VsPlayer || win.winner == Player.One) Confetti(stage, LocalBeads.current[win.winner])
        }

        // The first drop, then each player's first slide
        val tip = notice ?: when {
            !state.canPlay || state.hint != null -> null
            match.moves == 0 -> R.string.drag_hint
            match.moves in 6..7 -> R.string.slide_hint
            else -> null
        }
        if (tip != null) key(tip, wrongCount) {
            Box(Modifier.centredOn { Offset(stage.board.center.x, stage.board.bottom) }.zIndex(3f)) {
                Box(Modifier.enter(0).outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    Label(stringResource(tip), 15.sp, font = Fredoka, weight = FontWeight.Bold)
                }
            }
        }
    }
}

/** The nine points. Those the bead in hand can reach open up, the one under it lights up, and a hint pulses. */
@Composable
private fun Points(stage: Stage, open: List<Int>, target: Int?, hint: Move?) {
    val pulse = rememberInfiniteTransition(label = "hint")
    val beat by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "beat")
    val sizes = Beads.POINTS.map { point ->
        animateFloatAsState(if (point == target) 1.12f else if (point in open || point == hint?.to) 0.92f else 0.3f, tween(150), label = "point")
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
                point in open -> {
                    drawCircle(Color.White.copy(alpha = 0.55f), r, at)
                    drawCircle(Candy.Ink.copy(alpha = 0.6f), r - line / 2, at, style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(line * 2, line * 1.6f))))
                }
                else -> drawCircle(Candy.Ink, r, at)
            }
        }
    }
}

@Composable
private fun BeadPiece(bead: Int, state: UiState, stage: Stage, heldAt: Offset?, picked: Boolean, wrong: Int, modifier: Modifier) {
    val match = state.match
    val rest = stage.rest(match.beads, bead)
    val place = remember(stage) { Animatable(rest, Offset.VectorConverter) }
    LaunchedEffect(stage, rest, heldAt) {
        if (heldAt != null) place.snapTo(heldAt) else place.animateTo(rest, spring(0.65f, 420f))
    }

    val squash = remember { Animatable(0f) }
    val landed = match.last?.bead == bead
    LaunchedEffect(match.moves, landed) {
        if (!landed) return@LaunchedEffect
        // A CPU bead lands after its flight
        if (match.mode == Mode.VsCpu && bead > 2) delay(200)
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
        })
    }
    val win = match.result as? Result.Win
    val wins = win != null && win.winner == ownerOf(bead)
    val beat by rememberInfiniteTransition(label = "win").animateFloat(0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "beat")
    val grow by animateFloatAsState(if (heldAt != null) 1.25f else if (picked) 1.1f else 1f, spring(0.5f, 600f), label = "grow")
    val fade by animateFloatAsState(if (match.isOver && !wins) 0.6f else 1f, label = "fade")
    val color = LocalBeads.current[ownerOf(bead)]
    val hinted = state.hint?.bead == bead

    Canvas(
        modifier
            .zIndex(if (heldAt != null) 2f else 1f)
            .centredOn { heldAt ?: place.value }
            .size(with(LocalDensity.current) { stage.bead.toDp() })
            .graphicsLayer {
                val s = squash.value
                val scale = grow * if (wins) 1 + 0.12f * beat else 1f
                scaleX = scale * (1 + 0.2f * s)
                scaleY = scale * (1 - 0.15f * s)
                translationX = shake.value * 7.dp.toPx()
                alpha = fade
            },
    ) {
        if (picked || hinted) drawCircle(Candy.Yellow, size.minDimension / 2 + (if (hinted) 4 + 4 * beat else 6f).dp.toPx())
        bead(color)
    }
}

/** A ring spreading from where the last bead landed */
@Composable
private fun LandingRing(state: UiState, stage: Stage) {
    val last = state.match.last ?: return
    val spread = remember(state.match.moves) { Animatable(0f) }
    LaunchedEffect(state.match.moves) {
        delay(if (state.match.mode == Mode.VsCpu && last.bead > 2) 220 else 60)
        spread.animateTo(1f, tween(560))
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = spread.value
        if (t > 0 && t < 1) drawCircle(Color.White.copy(alpha = 0.9f * (1 - t)), stage.bead * (0.2f + 0.75f * t), stage.point(last.to), style = Stroke(4.dp.toPx()))
    }
}

@Composable
private fun WinningLine(stage: Stage, line: List<Int>) {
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
private fun Confetti(stage: Stage, color: Color) {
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

/** A player's bead, name, what they're doing and their wins so far. Lights up on their turn. */
@Composable
private fun PlayerCard(player: Player, state: UiState, vm: GameViewModel, stage: Stage) {
    val match = state.match
    val active = !state.paused && match.mayPlay(player)
    val thinking = active && match.isCpuTurn
    val limit = state.settings.timer * 1000
    val clock by if (active && !thinking && limit > 0) vm.clock.collectAsStateWithLifecycle() else remember { mutableStateOf(null) }
    val seconds = clock?.let { ceil(it / 1000f).toInt() }
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(250), label = "glow")
    val status = stringResource(
        when {
            !active -> R.string.waiting
            match.turn == null -> R.string.who_starts
            thinking -> R.string.thinking
            else -> R.string.your_turn
        },
    )
    val box: Rect = stage.card(player)
    val density = LocalDensity.current
    Box(
        Modifier
            .offset { IntOffset(box.left.roundToInt(), box.top.roundToInt()) }
            .size(with(density) { box.width.toDp() }, with(density) { box.height.toDp() })
            .graphicsLayer {
                scaleX = 1 + 0.02f * glow
                scaleY = scaleX
            }
            .drawBehind {
                val ring = 5.dp.toPx() * glow
                if (ring > 0) drawRoundRect(
                    Candy.Yellow, Offset(-ring, -ring), Size(size.width + 2 * ring, size.height + 2 * ring + 5.dp.toPx()),
                    androidx.compose.ui.geometry.CornerRadius(20.dp.toPx() + ring),
                )
            }
            .outlined(if (active) Candy.Cream else Candy.CreamDark, 20.dp, lift = 5.dp)
            .padding(horizontal = 14.dp),
    ) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            BeadDot(player, if (stage.landscape) 28.dp else 36.dp)
            Column(Modifier.weight(1f)) {
                Label(state.nameOf(player), 19.sp, maxLines = 1)
                Label(
                    if (seconds != null) stringResource(R.string.seconds_left, status, seconds) else status,
                    13.sp,
                    Modifier.semantics { if (active) liveRegion = LiveRegionMode.Polite },
                    if (seconds != null && seconds <= 3) Candy.RedDark else if (active) Candy.GreenDark else Candy.InkSoft,
                    Fredoka,
                    FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Box(Modifier.size(36.dp).outlined(Candy.Yellow, 99.dp), Alignment.Center) { Label("${state.series[player]}", 18.sp) }
        }
        clock?.let { left ->
            Canvas(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp).fillMaxWidth().height(4.dp)) {
                val end = size.width * (left.toFloat() / limit).coerceIn(0f, 1f)
                val y = size.height / 2
                drawLine(Candy.Ink.copy(alpha = 0.15f), Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
                val color = if (left <= 3000) Candy.Red else if (left <= limit / 2) Candy.Yellow else Candy.GreenDark
                if (end > 0) drawLine(color, Offset(0f, y), Offset(end, y), size.height, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun PauseMenu(vm: GameViewModel) = Overlay {
    CandyPanel(stringResource(R.string.pause_menu), tone = Tone.Blue, width = 310.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CandyButton(stringResource(R.string.resume), { vm.setPaused(false) }, Modifier.fillMaxWidth().enter(1), icon = Icons.Rounded.PlayArrow)
            CandyButton(stringResource(R.string.restart), vm::restart, Modifier.fillMaxWidth().enter(2), Tone.Yellow, icon = Icons.Rounded.Replay)
            CandyButton(stringResource(R.string.main_menu), vm::leaveGame, Modifier.fillMaxWidth().enter(3), Tone.Cream, ButtonSize.Small, Icons.Rounded.Home)
        }
    }
}

@Composable
private fun ResultCard(state: UiState, vm: GameViewModel) = Overlay {
    val match = state.match
    val winner = (match.result as? Result.Win)?.winner
    val cpu = match.mode == Mode.VsCpu
    val happy = winner != null && (!cpu || winner == Player.One)
    val title = when {
        winner == null -> stringResource(R.string.draw)
        !cpu -> stringResource(R.string.player_wins, state.nameOf(winner))
        happy -> stringResource(R.string.you_win)
        else -> stringResource(R.string.you_lose)
    }
    CandyPanel(title, tone = if (winner == null) Tone.Blue else if (happy) Tone.Green else Tone.Red, width = if (LocalWide.current) 560.dp else 320.dp) {
        Halves(
            first = {
                val turn by rememberInfiniteTransition(label = "rays").animateFloat(0f, 360f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "turn")
                Box(Modifier.fillMaxWidth().height(96.dp).drawBehind { if (happy) rays(110.dp.toPx(), turn, 0.9f) }, Alignment.Center) {
                    if (winner != null) BeadDot(winner, 80.dp, Modifier.enter(1))
                    else Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) { Player.entries.forEach { BeadDot(it, 64.dp, Modifier.enter(1 + it.ordinal)) } }
                }
                val why = when {
                    winner == null -> stringResource(R.string.draw_why)
                    !cpu -> null
                    happy -> stringResource(R.string.beat_cpu, stringResource(match.level.title))
                    else -> stringResource(R.string.cpu_beat_you)
                }
                if (why != null) Note(why, Modifier.enter(2))
                if (cpu && happy && state.stats.streak > 1) Label(stringResource(R.string.streak_now, state.stats.streak), 18.sp, Modifier.enter(3), Candy.GreenDark)
            },
            second = {
                val score = stringResource(R.string.score, state.series.one, state.series.two)
                Row(
                    Modifier.enter(3).outlined(Color.White, 99.dp).padding(horizontal = 18.dp, vertical = 9.dp).semantics(mergeDescendants = true) { contentDescription = score },
                    Arrangement.spacedBy(10.dp),
                    Alignment.CenterVertically,
                ) {
                    BeadDot(Player.One, 22.dp)
                    Label("${state.series.one} – ${state.series.two}", 24.sp)
                    BeadDot(Player.Two, 22.dp)
                }
                CandyButton(stringResource(R.string.replay), vm::restart, Modifier.fillMaxWidth().enter(4), icon = Icons.Rounded.Replay)
                CandyButton(stringResource(R.string.main_menu), vm::leaveGame, Modifier.width(220.dp).enter(5), Tone.Cream, ButtonSize.Small, Icons.Rounded.Home)
            },
        )
    }
}
