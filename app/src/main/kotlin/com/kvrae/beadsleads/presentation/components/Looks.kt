package com.kvrae.beadsleads.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Challenge
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.palette

// The looks to choose from and what unlocks them, for the settings, the achievements and the cards after a game

val Look.title get() = when (this) {
    BeadColors.Classic -> R.string.classic
    BeadColors.Lemon -> R.string.lemon
    BeadColors.Berry -> R.string.berry
    BeadColors.Royal -> R.string.royal
    BeadColors.Frost -> R.string.frost
    BeadColors.Ember -> R.string.ember
    BeadColors.Jungle -> R.string.jungle
    BeadColors.Gold -> R.string.gold
    BeadColors.Galaxy -> R.string.galaxy
    BeadColors.Magma -> R.string.magma
    Background.Sand -> R.string.sand
    Background.Garden -> R.string.garden
    Background.Ocean -> R.string.ocean
    Background.Night -> R.string.night
    Background.Volcano -> R.string.volcano
    Background.Aurora -> R.string.aurora
    Background.Fireflies -> R.string.fireflies
    Background.Starfall -> R.string.starfall
    BoardStyle.Honey -> R.string.honey
    BoardStyle.Walnut -> R.string.walnut
    BoardStyle.Ice -> R.string.ice
    BoardStyle.Rose -> R.string.rose
    BoardStyle.Mint -> R.string.mint
    BoardStyle.Lilac -> R.string.lilac
    BoardStyle.Neon -> R.string.neon
    BoardStyle.Crystal -> R.string.crystal
}

private val Look.kind get() = when (this) {
    is BeadColors -> R.string.look_beads
    is Background -> R.string.look_background
    is BoardStyle -> R.string.look_board
}

/** Such as "Board: ROSE" */
@Composable
fun Look.fullName() = stringResource(R.string.named, stringResource(kind), stringResource(title))

val Achievement.title get() = when (this) {
    Achievement.FirstWin -> R.string.first_win
    Achievement.FirstPuzzle -> R.string.first_puzzle
    Achievement.TenWins -> R.string.ten_wins
    Achievement.WinStreak -> R.string.five_streak
    Achievement.MatchWon -> R.string.match_winner
    Achievement.BeatHard -> R.string.beat_hard
    Achievement.PuzzleWeek -> R.string.puzzle_week
    Achievement.PerfectTen -> R.string.perfect_ten
    Achievement.FiftyWins -> R.string.fifty_wins
}

/** What to do for it */
val Achievement.task get() = when (this) {
    Achievement.FirstWin -> R.string.first_win_task
    Achievement.FirstPuzzle -> R.string.first_puzzle_task
    Achievement.TenWins -> R.string.ten_wins_task
    Achievement.WinStreak -> R.string.five_streak_task
    Achievement.MatchWon -> R.string.match_winner_task
    Achievement.BeatHard -> R.string.beat_hard_task
    Achievement.PuzzleWeek -> R.string.puzzle_week_task
    Achievement.PerfectTen -> R.string.perfect_ten_task
    Achievement.FiftyWins -> R.string.fifty_wins_task
}

val Challenge.task get() = when (this) {
    Challenge.Galaxy -> R.string.galaxy_task
    Challenge.Magma -> R.string.magma_task
    Challenge.Neon -> R.string.neon_task
    Challenge.Crystal -> R.string.crystal_task
    Challenge.Fireflies -> R.string.fireflies_task
    Challenge.Starfall -> R.string.starfall_task
}

/** A small sample: both beads, or a dot of the board's or the background's colour */
@Composable
fun LookSwatch(look: Look) {
    when (look) {
        is BeadColors -> Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
            val palette = look.palette
            val time = lookTime(palette.motion != null)
            listOf(palette.one, palette.two).forEach { color -> Canvas(Modifier.size(18.dp)) { bead(color, line = 2.dp.toPx(), motion = palette.motion, time = time.value) } }
        }
        is BoardStyle -> Box(Modifier.size(18.dp).outlined(look.colors.face, 99.dp, 2.dp))
        is Background -> Box(Modifier.size(18.dp).outlined(look.scene.swatch, 99.dp, 2.dp))
    }
}

/** A bigger sample, moving as it does in the game: both beads, a small board, or a window on the background */
@Composable
fun LookPreview(look: Look, size: Dp, modifier: Modifier = Modifier) {
    when (look) {
        is BeadColors -> {
            val palette = look.palette
            val time = lookTime(palette.motion != null)
            Canvas(modifier.size(size)) {
                val r = this.size.minDimension * 0.27f
                val line = 2.dp.toPx()
                bead(palette.one, Offset(r * 1.05f, this.size.height - r * 1.15f), r, line, motion = palette.motion, time = time.value)
                bead(palette.two, Offset(this.size.width - r * 1.05f, r * 1.15f), r, line, motion = palette.motion, time = time.value + 0.7f)
            }
        }
        is BoardStyle -> BoardArt(look, modifier.size(size))
        is Background -> Box(modifier.size(size).outlined(Candy.Ink, 14.dp, 0.dp).padding(2.dp).clip(RoundedCornerShape(12.dp))) {
            Scenery(look.scene, Modifier.fillMaxSize())
        }
    }
}

/** A new achievement, on the card after a game or a puzzle */
@Composable
fun UnlockedLook(achievement: Achievement, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().outlined(Candy.Yellow, 20.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        Arrangement.spacedBy(10.dp),
        Alignment.CenterVertically,
    ) {
        Image(Icons.Rounded.EmojiEvents, null, Modifier.size(30.dp), colorFilter = ColorFilter.tint(Candy.Ink))
        Column(Modifier.weight(1f)) {
            Label(stringResource(achievement.title), 18.sp, fit = true)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(Icons.Rounded.LockOpen, stringResource(R.string.unlocked), Modifier.size(16.dp), colorFilter = ColorFilter.tint(Candy.Ink))
                Note(achievement.reward.fullName(), color = Candy.Ink, align = TextAlign.Start)
            }
        }
        LookSwatch(achievement.reward)
    }
}

/** A gold cup with the winner's bead */
@Composable
fun Trophy(winner: Player, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(Modifier.size(96.dp).outlined(Candy.Yellow, 99.dp, lift = 5.dp), Alignment.Center) {
            Image(Icons.Rounded.EmojiEvents, null, Modifier.size(62.dp), colorFilter = ColorFilter.tint(Candy.Ink))
        }
        BeadDot(winner, 38.dp, Modifier.align(Alignment.BottomEnd).offset(8.dp, 6.dp))
    }
}
