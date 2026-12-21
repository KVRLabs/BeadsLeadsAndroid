package com.kvrae.beadsleads.presentation.menu

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.presentation.components.Backdrop
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.RoundButton
import com.kvrae.beadsleads.presentation.components.Scene
import com.kvrae.beadsleads.presentation.components.ScrollCentered
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
fun MenuScreen(state: MenuState, send: (MenuIntent) -> Unit) {
    Box {
        Backdrop(Scene.Sunset, beads = true)
        key(state.panel) {
            // The long panels scroll inside their card, under a back button that stays in reach
            ScrollCentered(scroll = state.panel !in setOf(MenuPanel.Level, MenuPanel.Players, MenuPanel.Puzzles, MenuPanel.Settings, MenuPanel.Stats, MenuPanel.Achievements, MenuPanel.Shop)) {
                when (state.panel) {
                    MenuPanel.Main -> MainMenu(state, send)
                    MenuPanel.Modes -> ModesPanel(send)
                    MenuPanel.Arcade -> ArcadePanel(send)
                    MenuPanel.Level -> LevelPanel(state.settings, state.arcade, send)
                    MenuPanel.Players -> PlayersPanel(state.settings, send)
                    MenuPanel.Puzzles -> PuzzlesPanel(state, send)
                    MenuPanel.Settings -> SettingsPanel(state, send)
                    MenuPanel.Stats -> StatsPanel(state.stats, send)
                    MenuPanel.Achievements -> AchievementsPanel(state, send)
                    MenuPanel.Shop -> ShopPanel(state, send)
                }
            }
        }
        if (state.offer != null) TutorialOffer(send)
    }
}

@Composable
private fun MainMenu(state: MenuState, send: (MenuIntent) -> Unit) {
    val logo = @Composable {
        val float = rememberInfiniteTransition(label = "logo")
        val t by float.animateFloat(-1f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "float")
        Image(
            painterResource(R.drawable.logo),
            stringResource(R.string.app_name),
            Modifier.width(250.dp).graphicsLayer {
                translationY = t * 4.dp.toPx()
                rotationZ = t
            },
            contentScale = ContentScale.FillWidth,
        )
    }
    val buttons = @Composable {
        Column(Modifier.width(if (LocalWide.current) 340.dp else 300.dp), Arrangement.spacedBy(12.dp)) {
            if (state.unfinished != null) CandyButton(stringResource(R.string.continue_game), { send(MenuIntent.Continue) }, Modifier.fillMaxWidth().enter(0), Tone.Red, icon = Icons.Rounded.History)
            val classic = @Composable { modifier: Modifier ->
                CandyButton(stringResource(R.string.classic_game), { send(MenuIntent.Open(MenuPanel.Modes)) }, modifier.enter(1), size = ButtonSize.Large, icon = Icons.Rounded.PlayArrow)
            }
            val arcade = @Composable { modifier: Modifier ->
                CandyButton(stringResource(R.string.arcade), { send(MenuIntent.Open(MenuPanel.Arcade)) }, modifier.enter(1), Tone.Yellow, ButtonSize.Large, Icons.Rounded.Bolt)
            }
            // Side by side where the screen is low
            if (LocalWide.current) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                classic(Modifier.weight(1f))
                arcade(Modifier.weight(1f))
            } else {
                classic(Modifier.fillMaxWidth())
                arcade(Modifier.fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth().enter(1), Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    CandyButton(stringResource(R.string.puzzles), { send(MenuIntent.Open(MenuPanel.Puzzles)) }, Modifier.fillMaxWidth(), Tone.Blue, icon = Icons.Rounded.Extension)
                    // Today's is still to solve
                    if (!state.puzzleSolved) {
                        val waiting = stringResource(R.string.daily_puzzle)
                        Box(Modifier.align(Alignment.TopEnd).offset(5.dp, (-5).dp).size(24.dp).outlined(Candy.Yellow, 99.dp, 3.dp).semantics { contentDescription = waiting }, Alignment.Center) { Label("1", 14.sp) }
                    }
                }
                CandyButton(stringResource(R.string.shop), { send(MenuIntent.Open(MenuPanel.Shop)) }, Modifier.weight(1f), Tone.Red, icon = Icons.Rounded.Storefront)
            }
            // The rest is needed less often: icons only, which screen readers name
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
                RoundButton(Icons.Rounded.Settings, stringResource(R.string.settings), { send(MenuIntent.Open(MenuPanel.Settings)) }, Modifier.enter(2), Tone.Blue, 64.dp)
                RoundButton(Icons.Rounded.BarChart, stringResource(R.string.stats), { send(MenuIntent.Open(MenuPanel.Stats)) }, Modifier.enter(3), Tone.Yellow, 64.dp)
                RoundButton(Icons.Rounded.EmojiEvents, stringResource(R.string.achievements), { send(MenuIntent.Open(MenuPanel.Achievements)) }, Modifier.enter(3), Tone.Red, 64.dp)
                RoundButton(Icons.Rounded.QuestionMark, stringResource(R.string.how_to_play), { send(MenuIntent.Learn) }, Modifier.enter(4), Tone.Cream, 64.dp)
            }
        }
    }
    if (LocalWide.current) {
        Row(horizontalArrangement = Arrangement.spacedBy(48.dp), verticalAlignment = Alignment.CenterVertically) {
            logo()
            buttons()
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            logo()
            buttons()
        }
    }
}
