package com.kvrae.beadsleads.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.model.BeadColors

object Candy {
    val Ink = Color(0xFF3B2314)
    val InkSoft = Color(0xFF8A6A4F)
    val Cream = Color(0xFFFFF7E6)
    val CreamDark = Color(0xFFFFECCC)
    val Sunken = Color(0xFFE9D9BF)
    val Yellow = Color(0xFFFFCF2E)
    val Green = Color(0xFF5CCF55)
    val GreenDark = Color(0xFF2F9E3A)
    val Red = Color(0xFFFF6161)
    val RedDark = Color(0xFFCC3434)
    val Night = Color(0xFF0B1129)
}

/** A button or ribbon colour: its fill and the darker lip along the bottom */
enum class Tone(val fill: Color, val lip: Color) {
    Green(Candy.Green, Candy.GreenDark),
    Yellow(Candy.Yellow, Color(0xFFE09B00)),
    Blue(Color(0xFF4AA8FF), Color(0xFF2A6FD6)),
    Red(Candy.Red, Candy.RedDark),
    Cream(Candy.Cream, Color(0xFFE8CFA6)),
}

/** How a bead of the shop's moves inside */
enum class BeadMotion { Galaxy, Magma }

@Immutable
data class BeadPalette(val one: Color, val two: Color, val marks: Boolean = false, val motion: BeadMotion? = null) {
    operator fun get(player: Player) = if (player == Player.One) one else two
}

val BeadColors.palette
    get() = when (this) {
        BeadColors.Classic -> BeadPalette(Color(0xFF2F6BFF), Color(0xFFFF4B4B))
        BeadColors.Lemon -> BeadPalette(Color(0xFF33C94A), Color(0xFFFFD21F))
        BeadColors.Berry -> BeadPalette(Color(0xFFFF5FA2), Color(0xFF1FC7B6))
        BeadColors.Royal -> BeadPalette(Color(0xFF8B5CF6), Color(0xFFFF9F2E))
        BeadColors.Frost -> BeadPalette(Color(0xFF6FD8FF), Color(0xFF6A3DE8))
        BeadColors.Ember -> BeadPalette(Color(0xFFFF6A2B), Color(0xFF3B55C4))
        BeadColors.Jungle -> BeadPalette(Color(0xFF1E9E57), Color(0xFFFF8AC0))
        BeadColors.Gold -> BeadPalette(Color(0xFFFFC61F), Color(0xFF4A4F6E))
        BeadColors.Galaxy -> BeadPalette(Color(0xFF5B4BFF), Color(0xFFD13BFF), motion = BeadMotion.Galaxy)
        BeadColors.Magma -> BeadPalette(Color(0xFFFF5A1F), Color(0xFF8C2BD9), motion = BeadMotion.Magma)
    }

val LocalBeads = staticCompositionLocalOf { BeadColors.Classic.palette }

@OptIn(ExperimentalTextApi::class)
private fun fredoka(weight: FontWeight) =
    Font(R.font.fredoka, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

@OptIn(ExperimentalTextApi::class)
private fun baloo(weight: FontWeight) =
    Font(R.font.baloo_arabic, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

@Immutable
class Fonts(
    /** Titles and buttons */
    val display: FontFamily,
    /** Small text */
    val text: FontFamily,
    /** Arabic letters join up: space between them would tear words apart */
    val spaced: Boolean,
) {
    companion object {
        val Latin = Fonts(FontFamily(fredoka(FontWeight.Bold)), FontFamily(fredoka(FontWeight.Medium), fredoka(FontWeight.Bold)), spaced = true)

        /** Fredoka has no Arabic letters; this one is as round, and has the digits too */
        val Arabic = Fonts(FontFamily(baloo(FontWeight.Bold)), FontFamily(baloo(FontWeight.Medium), baloo(FontWeight.Bold)), spaced = false)
    }
}

val LocalFonts = staticCompositionLocalOf { Fonts.Latin }
