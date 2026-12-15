package com.kvrae.beadsleads.presentation.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.model.Verdict
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import com.kvrae.beadsleads.presentation.theme.Tone

/** Takes the top bar's place in a review: steps through the moves and says how good each one was */
@Composable
internal fun ReviewBar(state: GameState, review: ReviewState, send: (GameIntent) -> Unit) {
    val move = review.move
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.previous_move), { send(GameIntent.StepReview(-1)) })
            Label(
                stringResource(R.string.move_of, review.at, review.review.moves.size),
                18.sp,
                Modifier.weight(1f, fill = false).outlined(Candy.Cream, 99.dp, lift = 4.dp).padding(horizontal = 18.dp, vertical = 10.dp),
                align = TextAlign.Center,
                fit = true,
            )
            RoundButton(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.next_move), { send(GameIntent.StepReview(1)) })
            RoundButton(Icons.Rounded.Close, stringResource(R.string.close_review), { send(GameIntent.CloseReview) }, tone = Tone.Red)
        }
        val text = if (move == null) {
            stringResource(
                R.string.review_summary,
                state.nameOf(Player.One), review.review.mistakesOf(Player.One),
                state.nameOf(Player.Two), review.review.mistakesOf(Player.Two),
            )
        } else {
            stringResource(
                R.string.review_move,
                state.nameOf(move.player),
                stringResource(
                    when (move.verdict) {
                        Verdict.Good -> R.string.verdict_good
                        Verdict.Slow -> R.string.verdict_slow
                        Verdict.MissedWin -> R.string.verdict_missed_win
                        Verdict.Blunder -> R.string.verdict_blunder
                    },
                ),
            )
        }
        Label(
            text,
            15.sp,
            Modifier.outlined(Candy.Cream, 20.dp, lift = 4.dp).padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            when (move?.verdict) {
                null -> Candy.Ink
                Verdict.Good -> Candy.GreenDark
                Verdict.Slow -> Candy.InkSoft
                Verdict.MissedWin, Verdict.Blunder -> Candy.RedDark
            },
            LocalFonts.current.text,
            FontWeight.Bold,
            TextAlign.Center,
        )
    }
}
