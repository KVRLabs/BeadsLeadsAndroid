package com.kvrae.beadsleads.presentation.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.VSpace
import com.kvrae.beadsleads.presentation.components.enter
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone

@Composable
internal fun BackButton(i: Int, send: (MenuIntent) -> Unit) {
    VSpace(16.dp)
    CandyButton(stringResource(R.string.back), { send(MenuIntent.Back) }, Modifier.enter(i), Tone.Cream, ButtonSize.Small, Icons.AutoMirrored.Rounded.ArrowBack)
}

/** A row inside a card: slightly darker cream */
@Composable
internal fun Tile(i: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.enter(i).background(Candy.Ink.copy(alpha = 0.06f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 10.dp), Alignment.Center) { content() }
}
