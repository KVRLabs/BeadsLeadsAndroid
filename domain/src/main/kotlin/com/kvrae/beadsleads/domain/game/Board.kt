package com.kvrae.beadsleads.domain.game

enum class Player {
    One, Two;

    val other get() = if (this == One) Two else One

    /** Player one owns beads 0–2, player two beads 3–5 */
    val beads get() = if (this == One) 0..2 else 3..5
}

fun ownerOf(bead: Int) = if (bead < 3) Player.One else Player.Two

/** A bead to a point. With a [power], see there what it does: [Power.Freeze] names the opponent's bead and the point it is on. */
data class Move(val bead: Int, val to: Int, val power: Power? = null) {
    /** Whose move it is */
    val player get() = ownerOf(bead).let { if (power == Power.Freeze) it.other else it }
}

/**
 * The six beads on the 3×3 board: the point (0–8, row by row) each one sits on, or [TRAY].
 *
 * A player with beads in the tray places one on any free point. Once all three are on the board, a bead slides
 * along a line to a free neighbouring point, never over another bead. Three in a row, column or diagonal wins.
 */
data class Beads(val spots: List<Int> = List(6) { TRAY }) {

    operator fun get(bead: Int) = spots[bead]

    fun isFree(point: Int) = point !in spots

    fun isPlacing(player: Player) = player.beads.any { spots[it] == TRAY }

    fun canMove(move: Move): Boolean {
        if (!isFree(move.to)) return false
        val from = spots[move.bead]
        if (isPlacing(ownerOf(move.bead))) return from == TRAY
        return ADJACENT[from] has move.to
    }

    fun movesOf(bead: Int) = POINTS.map { Move(bead, it) }.filter(::canMove)

    fun movesOf(player: Player) = player.beads.flatMap(::movesOf)

    /** A bead on the point moved to only happens in a swap, and goes the other way */
    fun after(move: Move) = Beads(
        spots.mapIndexed { bead, spot -> if (bead == move.bead) move.to else if (spot == move.to) spots[move.bead] else spot },
    )

    fun isNextTo(from: Int, to: Int) = from != TRAY && ADJACENT[from] has to

    /** The points a player holds, as a bitmask */
    fun maskOf(player: Player) = player.beads.fold(0) { mask, bead -> if (spots[bead] == TRAY) mask else mask or (1 shl spots[bead]) }

    /** The line a player has completed, if any */
    fun lineOf(player: Player): List<Int>? {
        val mine = maskOf(player)
        return LINES.firstOrNull { line -> line.all { mine has it } }
    }

    /** The same for two positions that play alike: both players' points and who moves next */
    fun key(turn: Player) = maskOf(Player.One) or (maskOf(Player.Two) shl 9) or (turn.ordinal shl 18)

    companion object {
        const val TRAY = -1
        const val CENTER = 4
        val POINTS = 0..8
        val LINES = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6),
        )

        /** For each point, the points next to it along a line */
        internal val ADJACENT = IntArray(9) { point ->
            LINES.fold(0) { mask, line ->
                val i = line.indexOf(point)
                if (i < 0) mask else listOfNotNull(line.getOrNull(i - 1), line.getOrNull(i + 1)).fold(mask) { m, p -> m or (1 shl p) }
            }
        }
        internal val LINE_MASKS = LINES.map { it.fold(0) { m, p -> m or (1 shl p) } }.toIntArray()
    }
}

internal infix fun Int.has(point: Int) = this and (1 shl point) != 0
internal fun hasLine(mask: Int) = Beads.LINE_MASKS.any { mask and it == it }
