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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.model.Background
import com.kvrae.beadsleads.domain.model.BeadColors
import com.kvrae.beadsleads.domain.model.BoardStyle
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.domain.model.Starter
import com.kvrae.beadsleads.domain.model.achievement
import com.kvrae.beadsleads.domain.model.challenge
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.LookSwatch
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.bead
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.swatch
import com.kvrae.beadsleads.presentation.components.task
import com.kvrae.beadsleads.presentation.components.title
import com.kvrae.beadsleads.presentation.feedback.Cue
import com.kvrae.beadsleads.presentation.feedback.LocalFeedback
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
internal fun SettingsPanel(state: MenuState, send: (MenuIntent) -> Unit) {
    val settings = state.settings
    val tab = state.tab
    val wide = LocalWide.current
    CandyPanel(stringResource(R.string.settings), tone = Tone.Blue, width = if (wide) 680.dp else 350.dp, footer = { BackButton(4, send) }) {
        Tabs(tab) { send(MenuIntent.ShowTab(it)) }
        VSpace(12.dp)
        // Near the height of the tallest tab, so the card hardly moves when they change
        Box(Modifier.fillMaxWidth().heightIn(min = if (wide) 220.dp else 420.dp), Alignment.TopCenter) {
            key(tab) {
                when (tab) {
                    SettingsTab.General -> GeneralTab(state, send)
                    SettingsTab.Game -> GameTab(settings, send)
                    SettingsTab.Look -> LookTab(state, send)
                }
            }
        }
    }
}

@Composable
private fun GeneralTab(state: MenuState, send: (MenuIntent) -> Unit) {
    val settings = state.settings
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
            SwitchTile(3, stringResource(R.string.tutorial_offer_setting), settings.tutorialOffer) { send(MenuIntent.SetTutorialOffer(it)) }
            CandyButton(
                stringResource(if (sure) R.string.reset_confirm else R.string.reset_settings),
                {
                    if (sure) send(MenuIntent.ResetSettings)
                    sure = !sure
                },
                Modifier.fillMaxWidth().enter(4), Tone.Red, ButtonSize.Small, Icons.Rounded.Refresh,
            )
            if (state.sellsAdRemoval) AdRemovalTile(5, state, send)
            // Where the law asks for it, the choices made on the ad network's form can be changed
            if (state.adPrivacy) Tile(5) {
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    Label(stringResource(R.string.ad_privacy), 18.sp)
                    Note(stringResource(R.string.ad_privacy_note), align = TextAlign.Start)
                    CandyButton(stringResource(R.string.ad_privacy_choices), { send(MenuIntent.AdPrivacy) }, Modifier.fillMaxWidth(), Tone.Cream, ButtonSize.Small, Icons.Rounded.PrivacyTip)
                }
            }
            PolicyButton(6)
        },
    )
}

/** Google Play wants the policy linked in the game itself, not only on its store page */
@Composable
private fun PolicyButton(i: Int) {
    val browser = LocalUriHandler.current
    val url = stringResource(R.string.privacy_policy_url)
    CandyButton(
        stringResource(R.string.privacy_policy),
        // It throws on a phone with no browser
        { runCatching { browser.openUri(url) } },
        Modifier.fillMaxWidth().enter(i), Tone.Cream, ButtonSize.Small, Icons.Rounded.Policy,
    )
}

@Composable
private fun GameTab(settings: Settings, send: (MenuIntent) -> Unit) = Halves(
    gap = 10.dp,
    top = true,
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
        SwitchTile(4, stringResource(R.string.fair_start), settings.fairStart, stringResource(R.string.fair_start_note)) { send(MenuIntent.SetFairStart(it)) }
    },
)

/** Buying "Remove ads", or getting it back; once it's done, a thank-you */
@Composable
private fun AdRemovalTile(i: Int, state: MenuState, send: (MenuIntent) -> Unit) = Tile(i) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Label(stringResource(R.string.remove_ads), 18.sp)
        if (state.adFree) {
            Note(stringResource(R.string.ads_removed), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, TextAlign.Start)
            return@Column
        }
        Note(stringResource(R.string.remove_ads_note), align = TextAlign.Start)
        val note = when (state.purchaseNote) {
            PurchaseNote.Failed -> R.string.purchase_failed
            PurchaseNote.Pending -> R.string.purchase_pending
            PurchaseNote.NothingToRestore -> R.string.nothing_to_restore
            null -> null
        }
        if (note != null) Note(stringResource(note), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, TextAlign.Start, Candy.Ink)
        val ready = !state.buying
        CandyButton(stringResource(R.string.remove_ads), { if (ready) send(MenuIntent.RemoveAds) }, Modifier.fillMaxWidth().graphicsLayer { alpha = if (ready) 1f else 0.6f }, Tone.Green, ButtonSize.Small, Icons.Rounded.Block)
        CandyButton(stringResource(R.string.restore_purchase), { if (ready) send(MenuIntent.RestorePurchase) }, Modifier.fillMaxWidth().graphicsLayer { alpha = if (ready) 1f else 0.6f }, Tone.Cream, ButtonSize.Small, Icons.Rounded.Restore)
    }
}

@Composable
private fun LookTab(state: MenuState, send: (MenuIntent) -> Unit) {
    val settings = state.settings
    Halves(
        gap = 10.dp,
        top = true,
        first = {
            LookTile(0, R.string.bead_colors, BeadColors.entries, settings.beadColors, 2, state) { send(MenuIntent.SetBeadColors(it)) }
            SwitchTile(1, stringResource(R.string.marks), settings.marks, stringResource(R.string.marks_note)) { send(MenuIntent.SetMarks(it)) }
        },
        second = {
            LookTile(1, R.string.board, BoardStyle.entries, settings.board, 3, state) { send(MenuIntent.SetBoard(it)) }
            LookTile(2, R.string.background, Background.entries, settings.background, 2, state) { send(MenuIntent.SetBackground(it)) }
        },
    )
}

/** Looks still locked show a lock, and say what unlocks them when tapped: an achievement, or the shop */
@Composable
private fun <T : Look> LookTile(i: Int, label: Int, looks: List<T>, value: T, perRow: Int, state: MenuState, onChange: (T) -> Unit) {
    var asked by remember { mutableStateOf<Look?>(null) }
    ChoiceTile(
        i, stringResource(label), looks, value,
        {
            asked = it.takeUnless { _ -> state.canUse(it) }
            if (asked == null) onChange(it)
        },
        // The exclusive ones: in the shop, or with a challenge where there are no ads
        note = asked?.let { look ->
            val task = look.achievement?.task ?: look.challenge?.takeUnless { state.adsOffered }?.task
            if (task != null) stringResource(R.string.to_unlock, stringResource(task)) else stringResource(R.string.only_in_shop)
        },
        perRow = perRow,
        locked = { !state.canUse(it) },
        name = { stringResource(it.title) },
    ) { LookSwatch(it) }
}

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
internal fun SwitchTile(i: Int, label: String, on: Boolean, note: String? = null, onChange: (Boolean) -> Unit) {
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
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Label(label, 18.sp, fit = true)
                if (note != null) Note(note, align = TextAlign.Start)
            }
            Box(Modifier.width(72.dp).height(42.dp).outlined(if (on) Candy.Green else Candy.Sunken, 99.dp)) {
                Canvas(Modifier.offset(x, 4.dp).size(34.dp)) { bead(Color.White) }
            }
        }
    }
}

@Composable
internal fun <T> ChoiceTile(
    i: Int, label: String, options: List<T>, value: T, onChange: (T) -> Unit,
    note: String? = null, perRow: Int = options.size, locked: (T) -> Boolean = { false }, name: @Composable (T) -> String,
    swatch: (@Composable (T) -> Unit)? = null,
) {
    val feedback = LocalFeedback.current
    Tile(i) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Label(label, 18.sp)
            Column(Modifier.fillMaxWidth().outlined(Candy.Sunken, 26.dp).padding(6.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
                options.chunked(perRow).forEach { row ->
                    Row {
                        row.forEach { option ->
                            val picked = option == value
                            val isLocked = locked(option)
                            val lock = stringResource(R.string.locked)
                            Row(
                                Modifier
                                    .weight(1f)
                                    .selectable(picked, remember { MutableInteractionSource() }, null, role = Role.RadioButton) {
                                        feedback(if (isLocked) Cue.Fail else Cue.Click)
                                        onChange(option)
                                    }
                                    .semantics { if (isLocked) stateDescription = lock }
                                    .graphicsLayer { alpha = if (isLocked) 0.7f else 1f }
                                    .then(if (picked) Modifier.outlined(Candy.Yellow, 99.dp, 3.dp) else Modifier)
                                    .height(40.dp)
                                    .padding(horizontal = 6.dp),
                                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                Alignment.CenterVertically,
                            ) {
                                if (swatch != null) Box(contentAlignment = Alignment.Center) {
                                    swatch(option)
                                    if (isLocked) Box(Modifier.size(17.dp).background(Candy.Cream, CircleShape), Alignment.Center) {
                                        Image(Icons.Rounded.Lock, null, Modifier.size(13.dp), colorFilter = ColorFilter.tint(Candy.Ink))
                                    }
                                }
                                Label(name(option), 16.sp, color = if (picked) Candy.Ink else Candy.InkSoft, fit = true)
                            }
                        }
                    }
                }
            }
            if (note != null) Note(note, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, TextAlign.Start)
        }
    }
}
