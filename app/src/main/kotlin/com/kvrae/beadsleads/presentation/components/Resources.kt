package com.kvrae.beadsleads.presentation.components

import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Level

val Level.title get() = when (this) {
    Level.Easy -> R.string.easy
    Level.Normal -> R.string.normal
    Level.Hard -> R.string.hard
}
