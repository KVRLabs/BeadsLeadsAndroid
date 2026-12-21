package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.model.LOOKS
import com.kvrae.beadsleads.domain.model.Look
import com.kvrae.beadsleads.domain.model.achievement
import com.kvrae.beadsleads.domain.model.challenge
import com.kvrae.beadsleads.domain.model.adPrice
import com.kvrae.beadsleads.domain.model.isExclusive
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Halves
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.LocalWide
import com.kvrae.beadsleads.presentation.components.LookPreview
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.components.fullName
import com.kvrae.beadsleads.presentation.components.outlined
import com.kvrae.beadsleads.presentation.components.task
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

/**
 * The looks that ads unlock: those only ads unlock first, then those an achievement unlocks too. Without ads, a
 * challenge unlocks each of the first ones, and an achievement each of the others.
 */
@Composable
internal fun ShopPanel(state: MenuState, send: (MenuIntent) -> Unit) {
    val priced = LOOKS.filter { it.adPrice != null }
    CandyPanel(stringResource(R.string.shop), tone = Tone.Red, width = if (LocalWide.current) 680.dp else 350.dp, footer = { BackButton(6, send) }) {
        if (state.adsOffered) Section(0, R.string.shop_exclusive, R.string.shop_exclusive_note) else Section(0, R.string.challenges, R.string.shop_challenges_note)
        Cards(priced.filter { it.isExclusive }, state, send)
        VSpace(14.dp)
        if (state.adsOffered) Section(2, R.string.shop_earn, R.string.shop_earn_note) else Section(2, R.string.shop_play, R.string.shop_play_note)
        Cards(priced.filterNot { it.isExclusive }, state, send)
    }
}

@Composable
private fun Section(i: Int, title: Int, note: Int) {
    Column(Modifier.fillMaxWidth().enter(i)) {
        Label(stringResource(title), 19.sp)
        Note(stringResource(note), align = TextAlign.Start)
    }
    VSpace(8.dp)
}

@Composable
private fun Cards(looks: List<Look>, state: MenuState, send: (MenuIntent) -> Unit) {
    val cards = @Composable { some: List<Look> ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { some.forEach { LookCard(it, state, send) } }
    }
    val (first, second) = looks.chunked((looks.size + 1) / 2).let { it[0] to it.getOrElse(1) { emptyList() } }
    Halves(gap = 8.dp, top = true, first = { cards(first) }, second = { cards(second) })
}

@Composable
private fun LookCard(look: Look, state: MenuState, send: (MenuIntent) -> Unit) {
    val owned = state.canUse(look)
    val price = look.adPrice ?: return
    val watched = (state.watched[look] ?: 0).coerceAtMost(price)
    Tile(1, Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                LookPreview(look, 64.dp)
                Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                    Label(look.fullName(), 16.sp, fit = true)
                    when {
                        state.inUse(look) -> Note(stringResource(R.string.in_use), color = Candy.GreenDark, align = TextAlign.Start)
                        owned -> Note(stringResource(R.string.unlocked), color = Candy.GreenDark, align = TextAlign.Start)
                        else -> {
                            if (state.adsOffered) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Pips(watched, price)
                                Note(pluralStringResource(R.plurals.ads_watched, price, watched, price), align = TextAlign.Start)
                            }
                            if (!state.adsOffered) look.challenge?.let {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Label("${it.progress(state.stats, state.puzzles)}/${it.goal}", 14.sp, color = Candy.InkSoft)
                                    Note(stringResource(it.task), Modifier.weight(1f), align = TextAlign.Start)
                                }
                            }
                            look.achievement?.let { Note(stringResource(if (state.adsOffered) R.string.or_task else R.string.to_unlock, stringResource(it.task)), align = TextAlign.Start) }
                        }
                    }
                }
            }
            val note = state.shopNote?.takeIf { it.look == look }?.let {
                when (it.kind) {
                    ShopNote.Kind.Unlocked -> R.string.look_unlocked
                    ShopNote.Kind.Missed -> R.string.ad_missed
                    ShopNote.Kind.NoAd -> R.string.no_ad_now
                }
            }
            if (note != null) Note(stringResource(note), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, TextAlign.Start, Candy.Ink)
            when {
                state.inUse(look) -> Unit
                owned -> CandyButton(stringResource(R.string.use_look), { send(MenuIntent.Use(look)) }, Modifier.fillMaxWidth(), Tone.Blue, ButtonSize.Small, Icons.Rounded.Check)
                state.adsOffered -> {
                    // Waits while an ad plays, and while none has loaded
                    val ready = state.watchingFor == null && state.adsReady
                    CandyButton(
                        stringResource(R.string.watch_ad),
                        { if (state.watchingFor == null) send(MenuIntent.WatchFor(look)) },
                        Modifier.fillMaxWidth().graphicsLayer { alpha = if (ready) 1f else 0.6f },
                        Tone.Green,
                        ButtonSize.Small,
                        Icons.Rounded.PlayArrow,
                    )
                }
            }
        }
    }
}

/** A dot for each ad, filled for those watched */
@Composable
private fun Pips(watched: Int, price: Int) = Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
    repeat(price) { Box(Modifier.size(11.dp).outlined(if (it < watched) Candy.Yellow else Candy.Sunken, 99.dp, 2.dp)) }
}
