package com.kvrae.beadsleads.domain.model

enum class BeadColors { Classic, Lemon, Berry, Royal }
enum class Background { Sand, Garden, Ocean, Night }
enum class BoardStyle { Honey, Walnut, Ice }

/** Who makes the first move against the CPU */
enum class Starter { You, Cpu, Turns }

/** [tag] is the language's code, null to follow the phone */
enum class Language(val tag: String?) { System(null), English("en"), French("fr"), Arabic("ar") }

// Bead colours and backgrounds are saved by their place in the list: add new ones at the end

data class Settings(
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val beadColors: BeadColors = BeadColors.Classic,
    val background: Background = Background.Sand,
    /** Seconds per move; 0 is off */
    val timer: Int = 20,
    val board: BoardStyle = BoardStyle.Honey,
    val starter: Starter = Starter.You,
    /** One hint in this many turns; 0 is none */
    val hintEvery: Int = 3,
    val undo: Boolean = true,
    val language: Language = Language.System,
) {
    companion object {
        val TIMERS = listOf(0, 10, 20, 30)
        val HINTS = listOf(0, 3, 5)
    }
}
