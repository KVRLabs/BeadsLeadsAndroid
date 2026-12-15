package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.presentation.components.BeadDot
import com.kvrae.beadsleads.presentation.components.InkText
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.StateFlow

/** A player's bead, name, what they're doing and their wins so far. Lights up on their turn. */
@Composable
internal fun PlayerCard(player: Player, state: GameState, clock: StateFlow<Int?>, stage: Stage, direction: LayoutDirection) {
    val match = state.match
    val active = !state.paused && match.mayPlay(player)
    val thinking = active && match.isCpuTurn
    val limit = state.settings.timer * 1000
    val time by if (active && limit > 0) clock.collectAsStateWithLifecycle() else remember { mutableStateOf(null) }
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
                    CornerRadius(20.dp.toPx() + ring),
                )
            }
            .outlined(if (active) Candy.Cream else Candy.CreamDark, 20.dp, lift = 5.dp)
            .padding(horizontal = 10.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                TurnCounter(player, time, limit, if (stage.landscape) 40.dp else 48.dp)
                Column(Modifier.weight(1f)) {
                    Label(state.nameOf(player), 19.sp, fit = true)
                    Label(
                        status,
                        13.sp,
                        Modifier.semantics { if (active) liveRegion = LiveRegionMode.Polite },
                        if (active) Candy.GreenDark else Candy.InkSoft,
                        LocalFonts.current.text,
                        FontWeight.Bold,
                        fit = true,
                    )
                }
                Box(Modifier.size(36.dp).outlined(Candy.Yellow, 99.dp), Alignment.Center) { Label("${state.series[player]}", 18.sp) }
            }
        }
    }
}

/**
 * A player's bead. On their turn it counts down: the seconds left on the bead, and a ring around it that empties,
 * turning yellow halfway and red for the last three seconds.
 */
@Composable
private fun TurnCounter(player: Player, left: Int?, limit: Int, size: Dp) {
    Box(Modifier.size(size), Alignment.Center) {
        if (left == null) BeadDot(player, size * 0.8f)
        else {
            val seconds = ceil(left / 1000f).toInt()
            val color = if (left <= 3000) Candy.Red else if (left <= limit / 2) Candy.Yellow else Candy.Green
            Canvas(Modifier.fillMaxSize()) {
                val ink = 8.dp.toPx()
                val ring = 5.dp.toPx()
                val edge = Offset(ink / 2, ink / 2)
                val oval = Size(this.size.width - ink, this.size.height - ink)
                drawArc(Candy.Ink, 0f, 360f, false, edge, oval, style = Stroke(ink))
                drawArc(color, -90f, 360f * (left.toFloat() / limit).coerceIn(0f, 1f), false, edge, oval, style = Stroke(ring))
            }
            BeadDot(player, size * 0.72f, marked = false)
            val label = stringResource(R.string.seconds_left, seconds)
            InkText("$seconds", 19.sp, Modifier.clearAndSetSemantics { contentDescription = label })
        }
    }
}
