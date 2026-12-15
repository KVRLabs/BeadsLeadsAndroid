package com.kvrae.beadsleads.domain.game

/**
 * The whole game, solved. There are only about 6,800 positions, so they are all worked out once (retrograde
 * analysis, layer by layer, so every win is the fastest one and every loss the slowest).
 */
object Solver {
    private const val ALL = 0x1ff

    /**
     * Values from the side of the player to move, indexed by `me | opponent shl 9`. n > 0: wins on their nth move.
     * n < 0: loses (-1: already lost). 0: a draw with best play.
     */
    private val table: IntArray by lazy(::solve)

    /** Solves the game ahead of the first CPU move. Call it off the main thread. */
    fun warmUp() {
        table
    }

    fun value(beads: Beads, turn: Player) = value(beads.maskOf(turn), beads.maskOf(turn.other))

    internal fun value(me: Int, opponent: Int) = table[me or (opponent shl 9)]

    private fun nextMasks(me: Int, opponent: Int): List<Int> = buildList {
        val free = ALL and (me or opponent).inv()
        for (to in Beads.POINTS) {
            if (!(free has to)) continue
            if (me.countOneBits() < 3) add(me or (1 shl to))
            else for (from in Beads.POINTS) {
                if (me has from && Beads.ADJACENT[from] has to) add((me and (1 shl from).inv()) or (1 shl to))
            }
        }
    }

    private fun solve(): IntArray {
        val values = IntArray(1 shl 18)
        val open = ArrayList<Int>()
        for (me in 0..ALL) {
            if (me.countOneBits() > 3 || hasLine(me)) continue
            for (opponent in 0..ALL) {
                if (opponent and me != 0 || opponent.countOneBits() > 3) continue
                val key = me or (opponent shl 9)
                if (hasLine(opponent)) values[key] = -1 else open += key
            }
        }
        val children = open.map { key ->
            val opponent = key shr 9
            nextMasks(key and ALL, opponent).map { opponent or (it shl 9) }.toIntArray()
        }

        do {
            // Results are applied after the pass, so each layer only reads the one before it
            val found = ArrayList<Pair<Int, Int>>()
            open.forEachIndexed { i, key ->
                if (values[key] != 0) return@forEachIndexed
                var win = Int.MAX_VALUE
                var loss = 0
                var allLose = true
                for (child in children[i]) {
                    val v = values[child]
                    if (v < 0) win = minOf(win, -v)
                    if (v <= 0) allLose = false else loss = maxOf(loss, v)
                }
                if (win < Int.MAX_VALUE) found += key to win
                else if (allLose) found += key to -(loss + 1)
            }
            found.forEach { (key, v) -> values[key] = v }
        } while (found.isNotEmpty())
        return values
    }
}
