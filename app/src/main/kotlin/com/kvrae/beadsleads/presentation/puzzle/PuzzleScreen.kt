package com.kvrae.beadsleads.presentation.puzzle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.presentation.components.Backdrop
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.Overlay
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.Trophy
import com.kvrae.beadsleads.presentation.components.UnlockedLook
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.scene
import com.kvrae.beadsleads.presentation.game.GuidedBoard
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
fun PuzzleScreen(state: PuzzleState, send: (PuzzleIntent) -> Unit) {
    Box {
        Backdrop(state.settings.background.scene)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val side = maxWidth * 0.4f
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(side).fillMaxHeight().padding(start = 16.dp, top = 8.dp, bottom = 8.dp), Arrangement.SpaceBetween) {
                        TopRow(state, send)
                        Task(state)
                        ShowMe(state, send)
                    }
                    PuzzleBoard(state, send, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
                        TopRow(state, send)
                        Task(state)
                    }
                    PuzzleBoard(state, send, Modifier.weight(1f).fillMaxWidth())
                    Box(Modifier.padding(horizontal = 16.dp)) { ShowMe(state, send) }
                }
            }
        }
        if (state.solved) Solved(state, send)
    }
}

/** The way out, the name of the screen and the days in a row */
@Composable
private fun TopRow(state: PuzzleState, send: (PuzzleIntent) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        RoundButton(Icons.Rounded.Close, stringResource(R.string.leave_puzzle), { send(PuzzleIntent.Leave) })
        Box(Modifier.weight(1f), Alignment.Center) {
            Box(Modifier.outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Label(stringResource(R.string.day_streak, state.progress.streakOn(state.day)), 18.sp, fit = true)
            }
        }
    }
}

@Composable
private fun Task(state: PuzzleState) {
    Column(
        // A fixed least height, so the board stays put when the text changes
        Modifier.fillMaxWidth().outlined(Candy.Cream, 22.dp, lift = 5.dp).heightIn(min = 96.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        val match = state.match ?: return@Column
        val title = when {
            match.isOver -> stringResource(R.string.well_done)
            match.turn == Player.Two -> stringResource(R.string.thinking)
            else -> pluralStringResource(R.plurals.win_in, state.left, state.left)
        }
        Label(title, 22.sp, color = if (match.isOver) Candy.GreenDark else Candy.Ink, align = TextAlign.Center)
        if (!match.isOver) {
            Note(
                stringResource(if (state.missed) R.string.puzzle_missed else R.string.puzzle_task),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = if (state.missed) Candy.RedDark else Candy.Ink,
            )
        }
    }
}

@Composable
private fun PuzzleBoard(state: PuzzleState, send: (PuzzleIntent) -> Unit, modifier: Modifier) {
    if (state.match == null) Box(modifier)
    else GuidedBoard(state.match, state.shown, state.settings, { send(PuzzleIntent.Play(it)) }, modifier)
}

@Composable
private fun ShowMe(state: PuzzleState, send: (PuzzleIntent) -> Unit) = Box(Modifier.fillMaxWidth().height(61.dp), Alignment.Center) {
    if (state.match?.turn == Player.One && state.shown == null) {
        CandyButton(stringResource(R.string.show_me), { send(PuzzleIntent.ShowMe) }, tone = Tone.Yellow, size = ButtonSize.Small, icon = Icons.Rounded.Lightbulb)
    }
}

@Composable
private fun Solved(state: PuzzleState, send: (PuzzleIntent) -> Unit) = Overlay {
    CandyPanel(stringResource(R.string.puzzle_solved), tone = Tone.Green, width = if (LocalWide.current) 560.dp else 320.dp) {
        Halves(
            first = {
                Trophy(Player.One, Modifier.enter(1))
                Label(stringResource(R.string.day_streak, state.progress.streakOn(state.day)), 20.sp, Modifier.enter(2), Candy.GreenDark, align = TextAlign.Center)
                Note(stringResource(if (state.perfect) R.string.puzzle_perfect else R.string.puzzle_helped), Modifier.enter(2))
            },
            second = {
                state.unlocked.forEach { UnlockedLook(it, Modifier.enter(3)) }
                Note(stringResource(R.string.puzzle_tomorrow), Modifier.enter(3))
                CandyButton(stringResource(R.string.main_menu), { send(PuzzleIntent.Leave) }, Modifier.fillMaxWidth().enter(4), icon = Icons.Rounded.Home)
                CandyButton(stringResource(R.string.solve_again), { send(PuzzleIntent.Start) }, Modifier.width(220.dp).enter(5), Tone.Cream, ButtonSize.Small, Icons.Rounded.Replay)
            },
        )
    }
}
