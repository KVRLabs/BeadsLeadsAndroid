package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.presentation.components.BeadDot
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
import com.kvrae.beadsleads.presentation.game.icon
import com.kvrae.beadsleads.presentation.game.text
import com.kvrae.beadsleads.presentation.game.title
import com.kvrae.beadsleads.presentation.game.tone
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalFonts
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
            second = { CandyButton(stringResource(R.string.vs_player), { send(MenuIntent.Open(MenuPanel.Players)) }, Modifier.fillMaxWidth().enter(2), Tone.Green, ButtonSize.Large, Icons.Rounded.People) },
        )
        VSpace(14.dp)
        CandyButton(stringResource(R.string.arcade), { send(MenuIntent.Open(MenuPanel.Arcade)) }, Modifier.fillMaxWidth().enter(3), Tone.Red, ButtonSize.Large, Icons.Rounded.Bolt)
        BackButton(4, send)
    }
}

/** What the powers do, then who to play */
@Composable
internal fun ArcadePanel(send: (MenuIntent) -> Unit) {
    CandyPanel(stringResource(R.string.arcade), tone = Tone.Red, width = if (LocalWide.current) 640.dp else 330.dp) {
        Halves(
            first = {
                Power.entries.forEachIndexed { i, power ->
                    Tile(i, Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).outlined(power.tone.fill, 99.dp, 3.dp), Alignment.Center) {
                                Image(power.icon, null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(Color.White))
                            }
                            Column(Modifier.weight(1f)) {
                                Label(stringResource(power.title), 18.sp)
                                Note(stringResource(power.text), align = TextAlign.Start)
                            }
                        }
                    }
                }
            },
            second = {
                Note(stringResource(R.string.arcade_text), Modifier.enter(3))
                CandyButton(stringResource(R.string.vs_cpu), { send(MenuIntent.Open(MenuPanel.Level)) }, Modifier.fillMaxWidth().enter(4), Tone.Blue, icon = Icons.Rounded.SmartToy)
                CandyButton(stringResource(R.string.vs_player), { send(MenuIntent.Open(MenuPanel.Players)) }, Modifier.fillMaxWidth().enter(5), Tone.Green, icon = Icons.Rounded.People)
            },
        )
        BackButton(6, send)
    }
}

@Composable
internal fun LevelPanel(settings: Settings, arcade: Boolean, send: (MenuIntent) -> Unit) {
    CandyPanel(stringResource(R.string.cpu_level), tone = Tone.Blue) {
        FirstTo(settings, send)
        VSpace(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Level.entries.forEachIndexed { i, level ->
                Column(Modifier.enter(i + 1), Arrangement.spacedBy(4.dp)) {
                    CandyButton(stringResource(level.title), { send(MenuIntent.Play(Mode.VsCpu, level)) }, Modifier.fillMaxWidth(), level.tone) { LevelDots(level) }
                    // With powers there are too many positions to know
                    Note(stringResource(if (arcade && level == Level.Hard) R.string.hard_arcade_text else level.text), Modifier.fillMaxWidth())
                }
            }
        }
        BackButton(4, send)
    }
}

/** Who plays, and how long */
@Composable
internal fun PlayersPanel(settings: Settings, send: (MenuIntent) -> Unit) {
    var one by rememberSaveable { mutableStateOf(settings.nameOne) }
    var two by rememberSaveable { mutableStateOf(settings.nameTwo) }
    CandyPanel(stringResource(R.string.vs_player), tone = Tone.Green, width = if (LocalWide.current) 640.dp else 330.dp) {
        Halves(
            first = {
                NameField(1, Player.One, one, stringResource(R.string.player_1), ImeAction.Next) { one = it }
                NameField(2, Player.Two, two, stringResource(R.string.player_2), ImeAction.Done) { two = it }
            },
            second = {
                FirstTo(settings, send)
                CandyButton(stringResource(R.string.play_game), { send(MenuIntent.PlayTogether(one, two)) }, Modifier.fillMaxWidth().enter(4), size = ButtonSize.Large, icon = Icons.Rounded.PlayArrow)
            },
        )
        BackButton(5, send)
    }
}

/** Single games, or a match to so many wins */
@Composable
private fun FirstTo(settings: Settings, send: (MenuIntent) -> Unit) = ChoiceTile(
    0, stringResource(R.string.first_to), Settings.FIRST_TO, settings.firstTo, { send(MenuIntent.SetFirstTo(it)) },
    name = { if (it == 0) stringResource(R.string.single_game) else stringResource(R.string.wins, it) },
)

@Composable
private fun NameField(i: Int, player: Player, name: String, standard: String, action: ImeAction, onChange: (String) -> Unit) {
    BasicTextField(
        name,
        { onChange(it.take(Settings.NAME_LENGTH)) },
        Modifier.fillMaxWidth().enter(i).semantics { contentDescription = standard },
        textStyle = TextStyle(Candy.Ink, 20.sp, fontFamily = LocalFonts.current.display),
        singleLine = true,
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = action),
        cursorBrush = SolidColor(Candy.Ink),
    ) { field ->
        Row(
            Modifier.outlined(Color.White, 20.dp).heightIn(min = 56.dp).padding(horizontal = 14.dp),
            Arrangement.spacedBy(10.dp),
            Alignment.CenterVertically,
        ) {
            BeadDot(player, 30.dp)
            Box(Modifier.weight(1f), Alignment.CenterStart) {
                if (name.isEmpty()) Label(standard, 20.sp, color = Candy.InkSoft)
                field()
            }
        }
    }
}
