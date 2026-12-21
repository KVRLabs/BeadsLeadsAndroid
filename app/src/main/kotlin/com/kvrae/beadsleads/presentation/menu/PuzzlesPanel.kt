package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.LocalFeedback
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

/** Today's puzzle, then all of them by the moves they take */
@Composable
internal fun PuzzlesPanel(state: MenuState, send: (MenuIntent) -> Unit) {
    val wide = LocalWide.current
    CandyPanel(stringResource(R.string.puzzles), tone = Tone.Blue, width = if (wide) 640.dp else 340.dp, footer = { BackButton(4, send) }) {
        CandyButton(
            stringResource(if (state.puzzleSolved) R.string.puzzle_done else R.string.daily_puzzle), { send(MenuIntent.SolvePuzzle()) },
            Modifier.fillMaxWidth().enter(1), if (state.puzzleSolved) Tone.Cream else Tone.Green, if (state.puzzleSolved) ButtonSize.Medium else ButtonSize.Large,
            if (state.puzzleSolved) Icons.Rounded.CheckCircle else Icons.Rounded.Today,
        )
        VSpace(14.dp)
        Note(stringResource(R.string.collection_count, state.collection.solved.size, state.puzzleMoves.size, state.collection.perfect.size), Modifier.enter(2))
        val perRow = if (wide) 10 else 5
        state.puzzleMoves.withIndex().groupBy({ it.value }, { it.index }).forEach { (moves, numbers) ->
            VSpace(12.dp)
            Label(pluralStringResource(R.plurals.win_in, moves, moves), 18.sp, Modifier.fillMaxWidth().enter(3))
            VSpace(8.dp)
            Column(Modifier.fillMaxWidth().enter(3), Arrangement.spacedBy(8.dp)) {
                numbers.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { PuzzleTile(it, state, Modifier.weight(1f)) { send(MenuIntent.SolvePuzzle(it)) } }
                        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Yellow with a star once solved without a mistake, green when solved at all */
@Composable
private fun PuzzleTile(number: Int, state: MenuState, modifier: Modifier, open: () -> Unit) {
    val feedback = LocalFeedback.current
    val perfect = number in state.collection.perfect
    val solved = number in state.collection.solved
    val name = stringResource(R.string.puzzle_number, number + 1)
    val how = stringResource(if (perfect) R.string.perfect else if (solved) R.string.solved else R.string.not_solved)
    val click = {
        feedback(Cue.Click)
        open()
    }
    Column(
        modifier
            .height(50.dp)
            .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = click)
            .outlined(if (perfect) Candy.Yellow else if (solved) Candy.Green else Candy.Cream, 16.dp, 3.dp, 3.dp)
            .clearAndSetSemantics {
                contentDescription = name
                stateDescription = how
                role = Role.Button
                onClick {
                    click()
                    true
                }
            },
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Label("${number + 1}", 18.sp)
        if (perfect) Image(Icons.Rounded.Star, null, Modifier.size(14.dp), colorFilter = ColorFilter.tint(Candy.Ink))
    }
}
