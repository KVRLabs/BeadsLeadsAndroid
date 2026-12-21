package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Level

// The shop: looks unlocked by playing, or with ads, and a few only with ads. Where there are no ads, a challenge
// unlocks each of those instead.

/** Animated looks that only ads unlock */
val EXCLUSIVE: Set<Look> = setOf(BeadColors.Galaxy, BeadColors.Magma, BoardStyle.Neon, BoardStyle.Crystal, Background.Fireflies, Background.Starfall)

val Look.isExclusive get() = this in EXCLUSIVE

/** Every look, beads first, then boards and backgrounds */
val LOOKS: List<Look> = BeadColors.entries + BoardStyle.entries + Background.entries

/** The ads that unlock a look: fewer for those an achievement unlocks too. Null for the free ones. */
val Look.adPrice: Int?
    get() = when {
        isExclusive -> 4
        achievement != null -> 3
        else -> null
    }

/**
 * Free, or its achievement reached, or enough ads watched for it. [watched] counts the ads watched for each look; a
 * look once unlocked stays so, as both only grow.
 */
fun Look.isUnlocked(unlocked: Set<Achievement>, watched: Map<Look, Int>): Boolean {
    val price = adPrice ?: return true
    return achievement?.let { it in unlocked } == true || (watched[this] ?: 0) >= price
}

/** Saved under this name: don't change it */
val Look.key get() = "${this::class.simpleName}.${(this as Enum<*>).name}"

/**
 * In a build without ads, what unlocks each [EXCLUSIVE] look: harder than an achievement. Reached once, the look is
 * the player's for good, as if its ads had been watched: see [unlocks].
 */
enum class Challenge(val goal: Int, val look: Look, private val count: (Stats, PuzzleProgress) -> Int) {
    Galaxy(25, BeadColors.Galaxy, { stats, _ -> stats.won }),
    Magma(5, BeadColors.Magma, { stats, _ -> stats.wins[Level.Hard] ?: 0 }),
    Neon(10, BoardStyle.Neon, { stats, _ -> stats.arcadeWins }),
    Crystal(30, BoardStyle.Crystal, { _, puzzles -> puzzles.solved }),
    Fireflies(14, Background.Fireflies, { _, puzzles -> puzzles.bestStreak }),
    Starfall(10, Background.Starfall, { stats, _ -> stats.bestStreak });

    /** How far along, up to [goal] */
    fun progress(stats: Stats, puzzles: PuzzleProgress) = count(stats, puzzles).coerceAtMost(goal)

    fun isReached(stats: Stats, puzzles: PuzzleProgress) = count(stats, puzzles) >= goal

    /** The ads that would have unlocked its look: what is kept once the challenge is reached */
    val unlocks get() = look.adPrice ?: 0
}

/** The challenge for this look, in a build without ads */
val Look.challenge get() = Challenge.entries.find { it.look == this }
