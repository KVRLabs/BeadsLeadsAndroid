package com.kvrae.beadsleads.domain.model

enum class BeadColors { Classic, Lemon }
enum class Background { Sand, Garden }

/** [tag] is the language's code, null to follow the phone */
enum class Language(val tag: String?) { System(null), English("en"), French("fr"), Arabic("ar") }

data class Settings(
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val beadColors: BeadColors = BeadColors.Classic,
    val background: Background = Background.Sand,
    /** Seconds per move; 0 is off */
    val timer: Int = 20,
    val language: Language = Language.System,
) {
    companion object {
        val TIMERS = listOf(0, 10, 20, 30)
    }
}
