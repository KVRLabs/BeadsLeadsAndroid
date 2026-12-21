package com.kvrae.beadsleads.domain.model

// The shop: looks unlocked by playing, or with ads, and a few only with ads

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
