package com.kvrae.beadsleads.presentation.menu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LevelDots
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.title
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
internal fun StatsPanel(stats: Stats, send: (MenuIntent) -> Unit) {
    var sure by remember { mutableStateOf(false) }
    val rate by animateFloatAsState(if (stats.played == 0) 0f else stats.won.toFloat() / stats.played, tween(700), label = "rate")
    val number = @Composable { i: Int, value: Int, label: Int, modifier: Modifier ->
        Tile(i, modifier) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label("$value", 32.sp)
                Label(stringResource(label), 13.sp, color = Candy.InkSoft, font = LocalFonts.current.text, weight = FontWeight.Bold)
            }
        }
    }
    CandyPanel(stringResource(R.string.stats), width = if (LocalWide.current) 640.dp else 330.dp, footer = { BackButton(8, send) }) {
        Note(stringResource(R.string.against_cpu), Modifier.enter(0))
        VSpace(12.dp)
        Halves(
            gap = 10.dp,
            first = {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    number(1, stats.played, R.string.games_played, Modifier.weight(1f))
                    number(2, stats.won, R.string.games_won, Modifier.weight(1f))
                }
                Box(Modifier.fillMaxWidth().height(18.dp).enter(3).outlined(Candy.Sunken, 99.dp, 3.dp).padding(3.dp)) {
                    if (rate > 0) Box(Modifier.fillMaxWidth(rate).fillMaxHeight().background(Candy.Green, RoundedCornerShape(99.dp)))
                }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    number(4, stats.streak, R.string.win_streak, Modifier.weight(1f))
                    number(5, stats.bestStreak, R.string.best_streak, Modifier.weight(1f))
                }
            },
            second = {
                Tile(6, Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                        Label(stringResource(R.string.wins_by_level), 13.sp, color = Candy.InkSoft, font = LocalFonts.current.text, weight = FontWeight.Bold)
                        Level.entries.forEach { level ->
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                                LevelDots(level)
                                Label(stringResource(level.title), 18.sp, Modifier.weight(1f))
                                Label("${stats.wins[level] ?: 0}", 20.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Image(Icons.Rounded.Bolt, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Candy.Ink))
                            Label(stringResource(R.string.arcade), 18.sp, Modifier.weight(1f))
                            Label("${stats.arcadeWins}", 20.sp)
                        }
                    }
                }
                if (stats.played > 0 || stats.arcadeWins > 0) {
                    CandyButton(
                        stringResource(if (sure) R.string.reset_confirm else R.string.reset_stats),
                        {
                            if (sure) send(MenuIntent.ResetStats)
                            sure = !sure
                        },
                        Modifier.fillMaxWidth().enter(7), Tone.Red, ButtonSize.Small, Icons.Rounded.Refresh,
                    )
                }
            },
        )
    }
}
