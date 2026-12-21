package com.kvrae.beadsleads.domain.game

/** What a player can do once in an arcade game, instead of a normal move. Saved by name: don't rename them. */
enum class Power {
    /** One of the player's beads goes to any free point further than a step */
    Jump,

    /** A bead of the opponent can't move on their next turn */
    Freeze,

    /** One of the player's beads trades places with a bead of the opponent next to it */
    Swap,
}

/**
 * The powers in a game. Both players get the same ones, after placing their beads, and everyone sees what is left.
 *
 * A power never finishes a line, so it can prepare a win but not be one. This is what keeps it fair: with all positions
 * solved, the best play is then a draw from every first move, the center too. If powers could win, the first player
 * always would.
 */
data class Arcade(
    val one: Set<Power> = Power.entries.toSet(),
    val two: Set<Power> = Power.entries.toSet(),
    /** The bead that can't move this turn */
    val frozen: Int? = null,
) {
    operator fun get(player: Player) = if (player == Player.One) one else two

    /** After [player]'s turn: what was frozen for it thaws */
    internal fun after(player: Player, move: Move): Arcade {
        val left = if (move.power == null) this[player] else this[player] - move.power
        return Arcade(if (player == Player.One) left else one, if (player == Player.Two) left else two, move.bead.takeIf { move.power == Power.Freeze })
    }

    /** Next to [Beads.key], which takes the lower 19 bits */
    internal val key get() = (bits(one) or (bits(two) shl 3) or (((frozen ?: -1) + 1) shl 6)) shl 19

    internal companion object {
        fun bits(powers: Set<Power>) = powers.fold(0) { bits, power -> bits or (1 shl power.ordinal) }
    }
}
