package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.LevelDots
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.title
import com.kvrae.beadsleads.presentation.theme.Tone

private val Level.text get() = when (this) {
    Level.Easy -> R.string.easy_text
    Level.Normal -> R.string.normal_text
    Level.Hard -> R.string.hard_text
}
private val Level.tone get() = when (this) {
    Level.Easy -> Tone.Green
    Level.Normal -> Tone.Yellow
    Level.Hard -> Tone.Red
}

@Composable
internal fun ModesPanel(send: (MenuIntent) -> Unit) {
    CandyPanel(stringResource(R.string.game_modes)) {
        Halves(
            first = { CandyButton(stringResource(R.string.vs_cpu), { send(MenuIntent.Open(MenuPanel.Level)) }, Modifier.fillMaxWidth().enter(1), Tone.Blue, ButtonSize.Large, Icons.Rounded.SmartToy) },
            second = { CandyButton(stringResource(R.string.vs_player), { send(MenuIntent.Play(Mode.VsPlayer)) }, Modifier.fillMaxWidth().enter(2), Tone.Green, ButtonSize.Large, Icons.Rounded.People) },
        )
        BackButton(3, send)
    }
}

@Composable
internal fun LevelPanel(send: (MenuIntent) -> Unit) {
    CandyPanel(stringResource(R.string.cpu_level), tone = Tone.Blue) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Level.entries.forEachIndexed { i, level ->
                Column(Modifier.enter(i + 1), Arrangement.spacedBy(4.dp)) {
                    CandyButton(stringResource(level.title), { send(MenuIntent.Play(Mode.VsCpu, level)) }, Modifier.fillMaxWidth(), level.tone) { LevelDots(level) }
                    Note(stringResource(level.text), Modifier.fillMaxWidth())
                }
            }
        }
        BackButton(4, send)
    }
}
