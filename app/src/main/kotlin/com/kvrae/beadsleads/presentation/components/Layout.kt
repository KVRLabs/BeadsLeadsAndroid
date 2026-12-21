package com.kvrae.beadsleads.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The screen is wider than tall and short (a phone on its side): cards lay out in two columns */
val LocalWide = compositionLocalOf { false }

/**
 * Centred inside the safe area, scrolling when the screen is too short. Without [scroll], the content gets the
 * screen's height at most, for a card that scrolls inside itself.
 */
@Composable
fun ScrollCentered(scroll: Boolean = true, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        CompositionLocalProvider(LocalWide provides (maxWidth > maxHeight && maxHeight < 560.dp)) {
            Box(
                Modifier.fillMaxSize()
                    .then(if (scroll) Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight) else Modifier)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                Alignment.Center,
            ) { content() }
        }
    }
}

/** Two halves of a card: stacked, or side by side on a short wide screen, where long ones line up at the [top] */
@Composable
fun Halves(gap: Dp = 14.dp, top: Boolean = false, first: @Composable () -> Unit, second: @Composable () -> Unit) {
    if (LocalWide.current) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp), if (top) Alignment.Top else Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(gap), Alignment.CenterHorizontally) { first() }
            Column(Modifier.weight(1f), Arrangement.spacedBy(gap), Alignment.CenterHorizontally) { second() }
        }
    } else {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap), Alignment.CenterHorizontally) {
            first()
            second()
        }
    }
}
