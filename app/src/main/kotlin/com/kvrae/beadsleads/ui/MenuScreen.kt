package com.kvrae.beadsleads.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.GameViewModel
import com.kvrae.beadsleads.MenuPanel
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.UiState
import com.kvrae.beadsleads.data.Background
import com.kvrae.beadsleads.data.BeadColors
import com.kvrae.beadsleads.data.Settings
import com.kvrae.beadsleads.data.Stats
import com.kvrae.beadsleads.game.Level
import com.kvrae.beadsleads.game.Mode
import com.kvrae.beadsleads.game.Player

val Background.image get() = if (this == Background.Sand) R.drawable.bg_default else R.drawable.bg_classic
val Level.title get() = when (this) {
    Level.Easy -> R.string.easy
    Level.Normal -> R.string.normal
    Level.Hard -> R.string.hard
}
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

/** Where Back goes from each panel */
val MenuPanel.parent get() = if (this == MenuPanel.Level) MenuPanel.Modes else MenuPanel.Main

@Composable
fun MenuScreen(state: UiState, vm: GameViewModel) {
    Box {
        Backdrop(R.drawable.wood, beads = true)
        key(state.panel) {
            ScrollCentered {
                when (state.panel) {
                    MenuPanel.Main -> MainMenu(vm::open)
                    MenuPanel.Modes -> ModesPanel(vm)
                    MenuPanel.Level -> LevelPanel(vm)
                    MenuPanel.Settings -> SettingsPanel(state.settings, vm::change) { vm.open(MenuPanel.Main) }
                    MenuPanel.Stats -> StatsPanel(state.stats, vm::resetStats) { vm.open(MenuPanel.Main) }
                    MenuPanel.HowTo -> HowToPanel { vm.open(MenuPanel.Main) }
                }
            }
        }
    }
}

@Composable
private fun MainMenu(open: (MenuPanel) -> Unit) {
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
        Column(Modifier.width(300.dp), Arrangement.spacedBy(12.dp)) {
            CandyButton(stringResource(R.string.play_game), { open(MenuPanel.Modes) }, Modifier.fillMaxWidth().enter(1), size = ButtonSize.Large, icon = Icons.Rounded.PlayArrow)
            CandyButton(stringResource(R.string.settings), { open(MenuPanel.Settings) }, Modifier.fillMaxWidth().enter(2), Tone.Blue, icon = Icons.Rounded.Settings)
            CandyButton(stringResource(R.string.stats), { open(MenuPanel.Stats) }, Modifier.fillMaxWidth().enter(3), Tone.Yellow, icon = Icons.Rounded.BarChart)
            CandyButton(stringResource(R.string.how_to_play), { open(MenuPanel.HowTo) }, Modifier.fillMaxWidth().enter(4), Tone.Cream, ButtonSize.Small, Icons.Rounded.QuestionMark)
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

@Composable
private fun BackButton(i: Int, onClick: () -> Unit) {
    VSpace(16.dp)
    CandyButton(stringResource(R.string.back), onClick, Modifier.enter(i), Tone.Cream, ButtonSize.Small, Icons.AutoMirrored.Rounded.ArrowBack)
}

@Composable
private fun ModesPanel(vm: GameViewModel) {
    CandyPanel(stringResource(R.string.game_modes)) {
        Halves(
            first = { CandyButton(stringResource(R.string.vs_cpu), { vm.open(MenuPanel.Level) }, Modifier.fillMaxWidth().enter(1), Tone.Blue, ButtonSize.Large, Icons.Rounded.SmartToy) },
            second = { CandyButton(stringResource(R.string.vs_player), { vm.start(Mode.VsPlayer) }, Modifier.fillMaxWidth().enter(2), Tone.Green, ButtonSize.Large, Icons.Rounded.People) },
        )
        BackButton(3) { vm.open(MenuPanel.Main) }
    }
}

@Composable
private fun LevelPanel(vm: GameViewModel) {
    CandyPanel(stringResource(R.string.cpu_level), tone = Tone.Blue) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Level.entries.forEachIndexed { i, level ->
                Column(Modifier.enter(i + 1), Arrangement.spacedBy(4.dp)) {
                    CandyButton(stringResource(level.title), { vm.start(Mode.VsCpu, level) }, Modifier.fillMaxWidth(), level.tone) { LevelDots(level) }
                    Note(stringResource(level.text), Modifier.fillMaxWidth())
                }
            }
        }
        BackButton(4) { vm.open(MenuPanel.Modes) }
    }
}

/** A row inside a card: slightly darker cream */
@Composable
private fun Tile(i: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.enter(i).background(Candy.Ink.copy(alpha = 0.06f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 10.dp), Alignment.Center) { content() }
}

@Composable
private fun SwitchTile(i: Int, label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val click = LocalClick.current
    val x by animateDpAsState(if (on) 34.dp else 4.dp, spring(0.55f, 600f), label = "thumb")
    Tile(i) {
        Row(
            Modifier.fillMaxWidth().toggleable(on, remember { MutableInteractionSource() }, null, role = Role.Switch) {
                click()
                onChange(it)
            },
            Arrangement.SpaceBetween,
            Alignment.CenterVertically,
        ) {
            Label(label, 18.sp)
            Box(Modifier.width(72.dp).height(42.dp).outlined(if (on) Candy.Green else Candy.Sunken, 99.dp)) {
                androidx.compose.foundation.Canvas(Modifier.offset(x, 4.dp).size(34.dp)) { bead(Color.White) }
            }
        }
    }
}

@Composable
private fun <T> ChoiceTile(i: Int, label: String, options: List<T>, value: T, onChange: (T) -> Unit, note: String? = null, name: @Composable (T) -> String, swatch: (@Composable (T) -> Unit)? = null) {
    val click = LocalClick.current
    Tile(i) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Label(label, 18.sp)
            Row(Modifier.fillMaxWidth().outlined(Candy.Sunken, 99.dp).padding(6.dp).selectableGroup()) {
                options.forEach { option ->
                    val picked = option == value
                    Row(
                        Modifier
                            .weight(1f)
                            .selectable(picked, remember { MutableInteractionSource() }, null, role = Role.RadioButton) {
                                click()
                                onChange(option)
                            }
                            .then(if (picked) Modifier.outlined(Candy.Yellow, 99.dp, 3.dp) else Modifier)
                            .height(40.dp),
                        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        Alignment.CenterVertically,
                    ) {
                        swatch?.invoke(option)
                        Label(name(option), 16.sp, color = if (picked) Candy.Ink else Candy.InkSoft, maxLines = 1)
                    }
                }
            }
            if (note != null) Note(note, align = TextAlign.Start)
        }
    }
}

@Composable
private fun SettingsPanel(settings: Settings, change: (Settings) -> Unit, back: () -> Unit) {
    CandyPanel(stringResource(R.string.settings), tone = Tone.Blue, width = if (LocalWide.current) 680.dp else 350.dp) {
        Halves(
            gap = 10.dp,
            first = {
                SwitchTile(1, stringResource(R.string.sound), settings.sound) { change(settings.copy(sound = it)) }
                SwitchTile(2, stringResource(R.string.vibration), settings.vibration) { change(settings.copy(vibration = it)) }
                ChoiceTile(
                    3, stringResource(R.string.move_timer), Settings.TIMERS, settings.timer, { change(settings.copy(timer = it)) },
                    note = stringResource(R.string.timer_note),
                    name = { if (it == 0) stringResource(R.string.off) else stringResource(R.string.seconds, it) },
                )
            },
            second = {
                ChoiceTile(
                    4, stringResource(R.string.bead_colors), BeadColors.entries, settings.beadColors, { change(settings.copy(beadColors = it)) },
                    name = { stringResource(if (it == BeadColors.Classic) R.string.classic else R.string.lemon) },
                ) { option ->
                    Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                        listOf(option.palette.one, option.palette.two).forEach { color ->
                            androidx.compose.foundation.Canvas(Modifier.size(18.dp)) { bead(color, line = 2.dp.toPx()) }
                        }
                    }
                }
                ChoiceTile(
                    5, stringResource(R.string.background), Background.entries, settings.background, { change(settings.copy(background = it)) },
                    name = { stringResource(if (it == Background.Sand) R.string.sand else R.string.garden) },
                ) { option ->
                    Box(Modifier.size(18.dp).outlined(if (option == Background.Sand) Color(0xFFD0BE98) else Color(0xFF4B7A38), 99.dp, 2.dp))
                }
            },
        )
        BackButton(6, back)
    }
}

@Composable
private fun StatsPanel(stats: Stats, reset: () -> Unit, back: () -> Unit) {
    var sure by remember { mutableStateOf(false) }
    val rate by animateFloatAsState(if (stats.played == 0) 0f else stats.won.toFloat() / stats.played, tween(700), label = "rate")
    val number = @Composable { i: Int, value: Int, label: Int, modifier: Modifier ->
        Tile(i, modifier) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label("$value", 32.sp)
                Label(stringResource(label), 13.sp, color = Candy.InkSoft, font = Fredoka, weight = FontWeight.Bold)
            }
        }
    }
    CandyPanel(stringResource(R.string.stats), width = if (LocalWide.current) 640.dp else 330.dp) {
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
                        Label(stringResource(R.string.wins_by_level), 13.sp, color = Candy.InkSoft, font = Fredoka, weight = FontWeight.Bold)
                        Level.entries.forEach { level ->
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                                LevelDots(level)
                                Label(stringResource(level.title), 18.sp, Modifier.weight(1f))
                                Label("${stats.wins[level] ?: 0}", 20.sp)
                            }
                        }
                    }
                }
                if (stats.played > 0) {
                    CandyButton(
                        stringResource(if (sure) R.string.reset_confirm else R.string.reset_stats),
                        {
                            if (sure) reset()
                            sure = !sure
                        },
                        Modifier.fillMaxWidth().enter(7), Tone.Red, ButtonSize.Small, Icons.Rounded.Refresh,
                    )
                }
            },
        )
        BackButton(8, back)
    }
}

@Composable
private fun HowToPanel(back: () -> Unit) {
    CandyPanel(stringResource(R.string.how_to_play), tone = Tone.Green, width = if (LocalWide.current) 640.dp else 350.dp) {
        Box(Modifier.size(132.dp).enter(1)) {
            Image(painterResource(R.drawable.board), null, Modifier.size(132.dp))
            listOf(0, 4, 8).forEachIndexed { i, point ->
                val at = pointOnBoard(point)
                BeadDot(Player.One, 26.dp, Modifier.offset(132.dp * at.x - 13.dp, 132.dp * at.y - 13.dp).enter(5 + i * 3))
            }
        }
        VSpace(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(R.string.rule_1, R.string.rule_2, R.string.rule_3, R.string.rule_4).forEachIndexed { i, rule ->
                Row(Modifier.height(IntrinsicSize.Min).enter(i + 2), Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(30.dp).outlined(Candy.Yellow, 99.dp, 3.dp), Alignment.Center) { Label("${i + 1}", 16.sp) }
                    Note(stringResource(rule), Modifier.weight(1f), TextAlign.Start, Candy.Ink)
                }
            }
        }
        VSpace(12.dp)
        Note(stringResource(R.string.tap_tip), Modifier.enter(6))
        BackButton(7, back)
    }
}
