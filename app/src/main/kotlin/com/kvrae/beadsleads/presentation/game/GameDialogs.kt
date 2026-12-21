package com.kvrae.beadsleads.presentation.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.presentation.components.BeadDot
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LevelButtons
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.Overlay
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.Trophy
import com.kvrae.beadsleads.presentation.components.UnlockedLook
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.rays
import com.kvrae.beadsleads.presentation.components.rememberShare
import com.kvrae.beadsleads.presentation.components.title
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
internal fun PauseMenu(isMatch: Boolean, fairStart: Boolean, send: (GameIntent) -> Unit) = Overlay {
    CandyPanel(stringResource(R.string.pause_menu), tone = Tone.Blue, width = 310.dp) {
        if (fairStart) {
            FairStartNote(Modifier.enter(0))
            VSpace(14.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CandyButton(stringResource(R.string.resume), { send(GameIntent.Resume) }, Modifier.fillMaxWidth().enter(1), icon = Icons.Rounded.PlayArrow)
            CandyButton(stringResource(if (isMatch) R.string.restart_match else R.string.restart), { send(GameIntent.Restart) }, Modifier.fillMaxWidth().enter(2), Tone.Yellow, icon = Icons.Rounded.Replay)
            CandyButton(stringResource(R.string.main_menu), { send(GameIntent.Leave) }, Modifier.fillMaxWidth().enter(3), Tone.Cream, ButtonSize.Small, Icons.Rounded.Home)
        }
    }
}

/** This game's rule that the board alone doesn't show */
@Composable
private fun FairStartNote(modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().outlined(Candy.CreamDark, 20.dp, 3.dp).padding(horizontal = 14.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
        Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(Icons.Rounded.Balance, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Candy.Ink))
            Label(stringResource(R.string.fair_start_on), 16.sp, Modifier.weight(1f, fill = false), fit = true)
        }
        Note(stringResource(R.string.fair_start_note), align = TextAlign.Start)
    }
}

/** A short ad for the undo or the hint now, instead of waiting: the player's choice, asked first */
@Composable
internal fun AdOfferCard(offer: AdOffer, missed: Boolean, send: (GameIntent) -> Unit) = Overlay {
    CandyPanel(stringResource(R.string.ad_offer_title), tone = Tone.Yellow, width = 310.dp) {
        Note(stringResource(if (offer == AdOffer.Undo) R.string.ad_offer_undo else R.string.ad_offer_hint), Modifier.enter(0))
        if (missed) {
            VSpace(8.dp)
            Note(stringResource(R.string.ad_missed), Modifier.enter(0), color = Candy.Ink)
        }
        VSpace(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CandyButton(stringResource(R.string.watch_ad), { send(GameIntent.WatchAd) }, Modifier.fillMaxWidth().enter(1), Tone.Yellow, icon = Icons.Rounded.PlayArrow)
            CandyButton(stringResource(R.string.not_now), { send(GameIntent.CloseAdOffer) }, Modifier.fillMaxWidth().enter(2), Tone.Cream, ButtonSize.Small)
        }
    }
}

/** The level of the game to restart */
@Composable
internal fun LevelChoice(arcade: Boolean, send: (GameIntent) -> Unit) = Overlay {
    CandyPanel(stringResource(R.string.cpu_level), tone = Tone.Blue) {
        LevelButtons(arcade) { send(GameIntent.RestartAt(it)) }
        VSpace(16.dp)
        CandyButton(stringResource(R.string.back), { send(GameIntent.Back) }, Modifier.enter(4), Tone.Cream, ButtonSize.Small, Icons.AutoMirrored.Rounded.ArrowBack)
    }
}

@Composable
internal fun ResultCard(state: GameState, send: (GameIntent) -> Unit) = Overlay {
    val match = state.match
    val winner = match.winner
    val cpu = match.mode == Mode.VsCpu
    val happy = winner != null && (!cpu || winner == Player.One)
    val series = state.series
    val matchOver = series.winner != null
    val title = when {
        winner == null -> stringResource(R.string.draw)
        !cpu -> stringResource(R.string.player_wins, state.nameOf(winner))
        happy -> stringResource(if (matchOver) R.string.match_won else R.string.you_win)
        else -> stringResource(if (matchOver) R.string.match_lost else R.string.you_lose)
    }
    CandyPanel(title, tone = if (winner == null) Tone.Blue else if (happy) Tone.Green else Tone.Red, width = if (LocalWide.current) 560.dp else 320.dp) {
        Halves(
            first = {
                val turn by rememberInfiniteTransition(label = "rays").animateFloat(0f, 360f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "turn")
                Box(Modifier.fillMaxWidth().height(96.dp).drawBehind { if (happy) rays(110.dp.toPx(), turn, 0.9f) }, Alignment.Center) {
                    if (winner != null && matchOver) Trophy(winner, Modifier.enter(1))
                    else if (winner != null) BeadDot(winner, 80.dp, Modifier.enter(1))
                    else Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) { Player.entries.forEach { BeadDot(it, 64.dp, Modifier.enter(1 + it.ordinal)) } }
                }
                val why = when {
                    winner == null -> stringResource(R.string.draw_why)
                    matchOver -> stringResource(R.string.match_over)
                    !cpu -> null
                    happy -> stringResource(R.string.beat_cpu, stringResource(match.level.title))
                    else -> stringResource(R.string.cpu_beat_you)
                }
                if (why != null) Note(why, Modifier.enter(2))
                if (cpu && happy && !match.isArcade && state.stats.streak > 1) Label(stringResource(R.string.streak_now, state.stats.streak), 18.sp, Modifier.enter(3), Candy.GreenDark)
            },
            second = {
                state.unlocked.forEach { UnlockedLook(it, Modifier.enter(3)) }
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
                if (series.target > 0 && !matchOver) Note(stringResource(R.string.first_to_wins, series.target), Modifier.enter(3))
                CandyButton(stringResource(if (series.target == 0) R.string.replay else if (matchOver) R.string.new_match else R.string.next_game), { send(GameIntent.Restart) }, Modifier.fillMaxWidth().enter(4), icon = Icons.Rounded.Replay)
                if (!match.isArcade || happy) Row(Modifier.width(220.dp).enter(5), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    if (!match.isArcade) CandyButton(stringResource(R.string.review), { send(GameIntent.OpenReview) }, Modifier.weight(1f), Tone.Blue, ButtonSize.Small, Icons.Rounded.Search)
                    if (happy) {
                        val boast = if (cpu) stringResource(R.string.share_win, stringResource(match.level.title)) else title
                        RoundButton(Icons.Rounded.Share, stringResource(R.string.share), rememberShare(match, boast, state.settings), tone = Tone.Yellow, size = 48.dp)
                    }
                }
                CandyButton(stringResource(R.string.main_menu), { send(GameIntent.Leave) }, Modifier.width(220.dp).enter(6), Tone.Cream, ButtonSize.Small, Icons.Rounded.Home)
            },
        )
    }
}
