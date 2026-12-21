package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.CandyPanel
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.components.Overlay
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.theme.Tone

/** Before a game: the tutorial first, or skip it for good. Back closes it. */
@Composable
internal fun TutorialOffer(send: (MenuIntent) -> Unit) = Overlay {
    CandyPanel(stringResource(R.string.tutorial_offer_title), tone = Tone.Green, width = 330.dp) {
        Note(stringResource(R.string.tutorial_offer_text), Modifier.enter(0))
        VSpace(16.dp)
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            CandyButton(stringResource(R.string.tutorial_offer_learn), { send(MenuIntent.Learn) }, Modifier.fillMaxWidth().enter(1), Tone.Green, icon = Icons.Rounded.School)
            CandyButton(stringResource(R.string.tutorial_offer_skip), { send(MenuIntent.SkipTutorial) }, Modifier.fillMaxWidth().enter(2), Tone.Cream, ButtonSize.Small, Icons.Rounded.SkipNext)
        }
        VSpace(10.dp)
        Note(stringResource(R.string.tutorial_offer_note), Modifier.enter(3))
    }
}
