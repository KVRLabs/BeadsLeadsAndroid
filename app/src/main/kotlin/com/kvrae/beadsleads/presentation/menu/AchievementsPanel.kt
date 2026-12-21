package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.LookSwatch
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.fullName
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.task
import com.kvrae.beadsleads.presentation.components.title
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
internal fun AchievementsPanel(state: MenuState, send: (MenuIntent) -> Unit) {
    CandyPanel(stringResource(R.string.achievements), tone = Tone.Red, width = if (LocalWide.current) 680.dp else 350.dp, footer = { BackButton(6, send) }) {
        Note(stringResource(R.string.achievements_count, state.unlocked.size, Achievement.entries.size), Modifier.enter(0))
        VSpace(12.dp)
        val tiles = @Composable { some: List<Achievement> -> some.forEach { AchievementTile(it, state) } }
        val (first, second) = Achievement.entries.chunked((Achievement.entries.size + 1) / 2)
        Halves(gap = 8.dp, top = true, first = { tiles(first) }, second = { tiles(second) })
    }
}

@Composable
private fun AchievementTile(achievement: Achievement, state: MenuState) {
    val done = achievement in state.unlocked
    Tile(1 + achievement.ordinal / 2, Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).outlined(if (done) Candy.Yellow else Candy.Sunken, 99.dp, 3.dp), Alignment.Center) {
                Image(
                    if (done) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                    stringResource(if (done) R.string.achieved else R.string.locked),
                    Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(if (done) Candy.Ink else Candy.InkSoft),
                )
            }
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Label(stringResource(achievement.title), 17.sp, Modifier.weight(1f), fit = true)
                    if (!done && achievement.goal > 1) Label("${achievement.progress(state.stats, state.puzzles)}/${achievement.goal}", 14.sp, color = Candy.InkSoft)
                }
                Note(stringResource(achievement.task), align = TextAlign.Start)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LookSwatch(achievement.reward)
                    Note(achievement.reward.fullName(), color = if (done) Candy.GreenDark else Candy.InkSoft, align = TextAlign.Start)
                }
            }
        }
    }
}
