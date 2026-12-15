package com.kvrae.beadsleads.presentation.menu

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.bead
import com.kvrae.beadsleads.presentation.components.colors
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.scene
import com.kvrae.beadsleads.presentation.components.swatch
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.LocalFeedback
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone
import com.kvrae.beadsleads.presentation.theme.palette

@Composable
internal fun SettingsPanel(settings: Settings, tab: SettingsTab, send: (MenuIntent) -> Unit) {
    val wide = LocalWide.current
    CandyPanel(stringResource(R.string.settings), tone = Tone.Blue, width = if (wide) 680.dp else 350.dp) {
        Tabs(tab) { send(MenuIntent.ShowTab(it)) }
        VSpace(12.dp)
        // Near the height of the tallest tab, so the card hardly moves when they change
        Box(Modifier.fillMaxWidth().heightIn(min = if (wide) 220.dp else 420.dp), Alignment.TopCenter) {
            key(tab) {
                when (tab) {
                    SettingsTab.General -> GeneralTab(settings, send)
                    SettingsTab.Game -> GameTab(settings, send)
                    SettingsTab.Look -> LookTab(settings, send)
                }
            }
        }
        BackButton(4, send)
    }
}

@Composable
private fun GeneralTab(settings: Settings, send: (MenuIntent) -> Unit) {
    var sure by remember { mutableStateOf(false) }
    Halves(
        gap = 10.dp,
        first = {
            ChoiceTile(
                0, stringResource(R.string.language), Language.entries, settings.language, { send(MenuIntent.SetLanguage(it)) },
                perRow = 2,
                name = {
                    // Each in its own words, to find the way back from a language you can't read
                    when (it) {
                        Language.System -> stringResource(R.string.language_auto)
                        Language.English -> "English"
                        Language.French -> "Français"
                        Language.Arabic -> "العربية"
                    }
                },
            )
        },
        second = {
            SwitchTile(1, stringResource(R.string.sound), settings.sound) { send(MenuIntent.SetSound(it)) }
            SwitchTile(2, stringResource(R.string.vibration), settings.vibration) { send(MenuIntent.SetVibration(it)) }
            CandyButton(
                stringResource(if (sure) R.string.reset_confirm else R.string.reset_settings),
                {
                    if (sure) send(MenuIntent.ResetSettings)
                    sure = !sure
                },
                Modifier.fillMaxWidth().enter(3), Tone.Red, ButtonSize.Small, Icons.Rounded.Refresh,
            )
        },
    )
}

@Composable
private fun GameTab(settings: Settings, send: (MenuIntent) -> Unit) = Halves(
    gap = 10.dp,
    first = {
        ChoiceTile(
            0, stringResource(R.string.move_timer), Settings.TIMERS, settings.timer, { send(MenuIntent.SetTimer(it)) },
            name = { if (it == 0) stringResource(R.string.off) else stringResource(R.string.seconds, it) },
        )
        ChoiceTile(
            1, stringResource(R.string.starter), Starter.entries, settings.starter, { send(MenuIntent.SetStarter(it)) },
            note = stringResource(R.string.starter_note),
            name = {
                stringResource(
                    when (it) {
                        Starter.You -> R.string.starter_you
                        Starter.Cpu -> R.string.starter_cpu
                        Starter.Turns -> R.string.starter_turns
                    },
                )
            },
        )
    },
    second = {
        ChoiceTile(
            2, stringResource(R.string.hints), Settings.HINTS, settings.hintEvery, { send(MenuIntent.SetHints(it)) },
            name = { if (it == 0) stringResource(R.string.off) else stringResource(R.string.hints_every, it) },
        )
        SwitchTile(3, stringResource(R.string.allow_undo), settings.undo) { send(MenuIntent.SetUndo(it)) }
    },
)

@Composable
private fun LookTab(settings: Settings, send: (MenuIntent) -> Unit) = Halves(
    gap = 10.dp,
    first = {
        ChoiceTile(
            0, stringResource(R.string.bead_colors), BeadColors.entries, settings.beadColors, { send(MenuIntent.SetBeadColors(it)) },
            perRow = 2,
            name = {
                stringResource(
                    when (it) {
                        BeadColors.Classic -> R.string.classic
                        BeadColors.Lemon -> R.string.lemon
                        BeadColors.Berry -> R.string.berry
                        BeadColors.Royal -> R.string.royal
                    },
                )
            },
        ) { option ->
            Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                listOf(option.palette.one, option.palette.two).forEach { color ->
                    Canvas(Modifier.size(18.dp)) { bead(color, line = 2.dp.toPx()) }
                }
            }
        }
    },
    second = {
        ChoiceTile(
            1, stringResource(R.string.board), BoardStyle.entries, settings.board, { send(MenuIntent.SetBoard(it)) },
            name = {
                stringResource(
                    when (it) {
                        BoardStyle.Honey -> R.string.honey
                        BoardStyle.Walnut -> R.string.walnut
                        BoardStyle.Ice -> R.string.ice
                    },
                )
            },
        ) { Swatch(it.colors.face) }
        ChoiceTile(
            2, stringResource(R.string.background), Background.entries, settings.background, { send(MenuIntent.SetBackground(it)) },
            perRow = 2,
            name = {
                stringResource(
                    when (it) {
                        Background.Sand -> R.string.sand
                        Background.Garden -> R.string.garden
                        Background.Ocean -> R.string.ocean
                        Background.Night -> R.string.night
                    },
                )
            },
        ) { Swatch(it.scene.swatch) }
    },
)

@Composable
private fun Swatch(color: Color) = Box(Modifier.size(18.dp).outlined(color, 99.dp, 2.dp))

private val SettingsTab.title get() = when (this) {
    SettingsTab.General -> R.string.tab_general
    SettingsTab.Game -> R.string.tab_game
    SettingsTab.Look -> R.string.tab_look
}
private val SettingsTab.icon get() = when (this) {
    SettingsTab.General -> Icons.Rounded.Tune
    SettingsTab.Game -> Icons.Rounded.SportsEsports
    SettingsTab.Look -> Icons.Rounded.Palette
}

@Composable
private fun Tabs(tab: SettingsTab, onPick: (SettingsTab) -> Unit) {
    val feedback = LocalFeedback.current
    Row(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(8.dp)) {
        SettingsTab.entries.forEach {
            val picked = it == tab
            Column(
                Modifier
                    .weight(1f)
                    .selectable(picked, remember { MutableInteractionSource() }, null, role = Role.Tab) {
                        feedback(Cue.Click)
                        onPick(it)
                    }
                    .outlined(if (picked) Candy.Yellow else Candy.Sunken, 18.dp, if (picked) 4.dp else 3.dp)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val color = if (picked) Candy.Ink else Candy.InkSoft
                Image(it.icon, null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(color))
                Label(stringResource(it.title), 13.sp, color = color, fit = true)
            }
        }
    }
}

@Composable
private fun SwitchTile(i: Int, label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val feedback = LocalFeedback.current
    val x by animateDpAsState(if (on) 34.dp else 4.dp, spring(0.55f, 600f), label = "thumb")
    Tile(i) {
        Row(
            Modifier.fillMaxWidth().toggleable(on, remember { MutableInteractionSource() }, null, role = Role.Switch) {
                feedback(Cue.Click)
                onChange(it)
            },
            Arrangement.SpaceBetween,
            Alignment.CenterVertically,
        ) {
            Label(label, 18.sp, Modifier.weight(1f).padding(end = 8.dp), fit = true)
            Box(Modifier.width(72.dp).height(42.dp).outlined(if (on) Candy.Green else Candy.Sunken, 99.dp)) {
                Canvas(Modifier.offset(x, 4.dp).size(34.dp)) { bead(Color.White) }
            }
        }
    }
}

@Composable
private fun <T> ChoiceTile(i: Int, label: String, options: List<T>, value: T, onChange: (T) -> Unit, note: String? = null, perRow: Int = options.size, name: @Composable (T) -> String, swatch: (@Composable (T) -> Unit)? = null) {
    val feedback = LocalFeedback.current
    Tile(i) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Label(label, 18.sp)
            Column(Modifier.fillMaxWidth().outlined(Candy.Sunken, 26.dp).padding(6.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
                options.chunked(perRow).forEach { row ->
                    Row {
                        row.forEach { option ->
                            val picked = option == value
                            Row(
                                Modifier
                                    .weight(1f)
                                    .selectable(picked, remember { MutableInteractionSource() }, null, role = Role.RadioButton) {
                                        feedback(Cue.Click)
                                        onChange(option)
                                    }
                                    .then(if (picked) Modifier.outlined(Candy.Yellow, 99.dp, 3.dp) else Modifier)
                                    .height(40.dp)
                                    .padding(horizontal = 6.dp),
                                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                Alignment.CenterVertically,
                            ) {
                                swatch?.invoke(option)
                                Label(name(option), 16.sp, color = if (picked) Candy.Ink else Candy.InkSoft, fit = true)
                            }
                        }
                    }
                }
            }
            if (note != null) Note(note, align = TextAlign.Start)
        }
    }
}
