package com.kvrae.beadsleads.presentation.tutorial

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.model.Lesson
import com.kvrae.beadsleads.presentation.components.Backdrop
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.Overlay
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.scene
import com.kvrae.beadsleads.presentation.game.GuidedBoard
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

private val Lesson.title get() = when (this) {
    Lesson.Place -> R.string.lesson_place
    Lesson.Slide -> R.string.lesson_slide
    Lesson.Block -> R.string.lesson_block
    Lesson.Win -> R.string.lesson_win
    Lesson.Jump -> R.string.lesson_jump
    Lesson.Freeze -> R.string.lesson_freeze
    Lesson.Swap -> R.string.lesson_swap
}
private val Lesson.task get() = when (this) {
    Lesson.Place -> R.string.lesson_place_task
    Lesson.Slide -> R.string.lesson_slide_task
    Lesson.Block -> R.string.lesson_block_task
    Lesson.Win -> R.string.lesson_win_task
    Lesson.Jump -> R.string.lesson_jump_task
    Lesson.Freeze -> R.string.lesson_freeze_task
    Lesson.Swap -> R.string.lesson_swap_task
}
private val Lesson.missed get() = when (this) {
    Lesson.Block -> R.string.lesson_block_missed
    Lesson.Jump -> R.string.lesson_jump_missed
    Lesson.Freeze -> R.string.lesson_freeze_missed
    Lesson.Swap -> R.string.lesson_swap_missed
    else -> R.string.lesson_win_missed
}
private val Lesson.praise get() = when (this) {
    Lesson.Place -> R.string.lesson_place_done
    Lesson.Slide -> R.string.lesson_slide_done
    Lesson.Block -> R.string.lesson_block_done
    Lesson.Win -> R.string.lesson_win_done
    Lesson.Jump -> R.string.lesson_jump_done
    Lesson.Freeze -> R.string.lesson_freeze_done
    Lesson.Swap -> R.string.lesson_swap_done
}

@Composable
fun TutorialScreen(state: TutorialState, send: (TutorialIntent) -> Unit) {
    Box {
        Backdrop(state.settings.background.scene)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val side = maxWidth * 0.4f
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(side).fillMaxHeight().padding(start = 16.dp, top = 8.dp, bottom = 8.dp), Arrangement.SpaceBetween) {
                        Progress(state.lesson, send)
                        Task(state)
                        Action(state, send)
                    }
                    Practice(state, send, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
                        Progress(state.lesson, send)
                        Task(state)
                    }
                    Practice(state, send, Modifier.weight(1f).fillMaxWidth())
                    Box(Modifier.padding(horizontal = 16.dp)) { Action(state, send) }
                }
            }
        }
        if (state.finished) Finished(send)
    }
}

/** The way out, and a bar for each lesson: done, going on, still to come */
@Composable
private fun Progress(lesson: Lesson, send: (TutorialIntent) -> Unit) {
    val label = stringResource(R.string.lesson_of, lesson.ordinal + 1, Lesson.entries.size)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        RoundButton(Icons.Rounded.Close, stringResource(R.string.leave_tutorial), { send(TutorialIntent.Leave) })
        Row(Modifier.weight(1f).semantics { contentDescription = label }, Arrangement.spacedBy(6.dp)) {
            Lesson.entries.forEach {
                val color = if (it < lesson) Candy.Green else if (it == lesson) Candy.Yellow else Candy.Cream
                Box(Modifier.weight(1f).height(18.dp).outlined(color, 99.dp, 3.dp))
            }
        }
    }
}

/** What to do, then how it went */
@Composable
private fun Task(state: TutorialState) {
    val text = if (state.solved) state.lesson.praise else if (state.missed) state.lesson.missed else state.lesson.task
    Column(
        // A fixed least height, so the board stays put when the text changes
        Modifier.fillMaxWidth().outlined(Candy.Cream, 22.dp, lift = 5.dp).heightIn(min = 112.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Label(
            stringResource(if (state.solved) R.string.well_done else state.lesson.title),
            20.sp,
            color = if (state.solved) Candy.GreenDark else Candy.Ink,
            align = TextAlign.Center,
        )
        key(text) {
            Note(
                stringResource(text),
                Modifier.enter(0).semantics { liveRegion = LiveRegionMode.Polite },
                color = if (state.missed) Candy.RedDark else Candy.Ink,
            )
        }
    }
}

/** The game's own board, so what is learned here works the same in a game */
@Composable
private fun Practice(state: TutorialState, send: (TutorialIntent) -> Unit, modifier: Modifier) =
    GuidedBoard(state.match, state.lesson.solution.takeIf { state.showing && !state.solved }, state.settings, { send(TutorialIntent.Play(it)) }, modifier)

@Composable
private fun Action(state: TutorialState, send: (TutorialIntent) -> Unit) = Box(Modifier.fillMaxWidth().height(61.dp), Alignment.Center) {
    if (state.solved) {
        CandyButton(stringResource(R.string.next), { send(TutorialIntent.Next) }, Modifier.fillMaxWidth().enter(1), icon = Icons.AutoMirrored.Rounded.ArrowForward)
    } else if (!state.showing) {
        CandyButton(stringResource(R.string.show_me), { send(TutorialIntent.ShowMe) }, Modifier.enter(1), Tone.Yellow, ButtonSize.Small, Icons.Rounded.Lightbulb)
    }
}

@Composable
private fun Finished(send: (TutorialIntent) -> Unit) = Overlay {
    CandyPanel(stringResource(R.string.ready), tone = Tone.Green, width = 350.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(R.string.tip_timer, R.string.tip_draw, R.string.tip_help, R.string.tip_tap, R.string.tip_level).forEachIndexed { i, tip ->
                Row(Modifier.enter(i + 1), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).outlined(Candy.Yellow, 99.dp, 3.dp))
                    Note(stringResource(tip), Modifier.weight(1f), TextAlign.Start, Candy.Ink)
                }
            }
        }
        VSpace(18.dp)
        CandyButton(stringResource(R.string.play_game), { send(TutorialIntent.PlayGame) }, Modifier.fillMaxWidth().enter(6), size = ButtonSize.Large, icon = Icons.Rounded.PlayArrow)
        VSpace(12.dp)
        CandyButton(stringResource(R.string.again), { send(TutorialIntent.Start) }, Modifier.enter(7), Tone.Cream, ButtonSize.Small, Icons.Rounded.Replay)
    }
}
