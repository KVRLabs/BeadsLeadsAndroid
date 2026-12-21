package com.kvrae.beadsleads.domain.model

/** How a part of the game looks. Some have to be unlocked: by an [Achievement], or with ads in the shop, see [adPrice]. */
sealed interface Look

/** New ones go at the end of each, where the [EXCLUSIVE] ones are: some are saved by their place */
enum class BeadColors : Look { Classic, Lemon, Berry, Royal, Frost, Ember, Jungle, Gold, Galaxy, Magma }
enum class Background : Look { Sand, Garden, Ocean, Night, Volcano, Aurora, Fireflies, Starfall }
enum class BoardStyle : Look { Honey, Walnut, Ice, Rose, Mint, Lilac, Neon, Crystal }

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
    /** The wins that decide a match; 0 plays single games */
    val firstTo: Int = 0,
    /** What the players of a two-player game call themselves; empty for "Player 1" and "Player 2" */
    val nameOne: String = "",
    val nameTwo: String = "",
    /** No player's first bead can go in the center */
    val fairStart: Boolean = false,
    /** A ring on one player's beads and a cross on the other's, to tell them apart without their colors */
    val marks: Boolean = false,
    /** Before a game, suggest the tutorial: until it's been seen, or skipped */
    val tutorialOffer: Boolean = true,
) {
    companion object {
        val TIMERS = listOf(0, 10, 20, 30)
        val HINTS = listOf(0, 3, 5)
        val FIRST_TO = listOf(0, 3, 5)
        const val NAME_LENGTH = 12
    }
}
