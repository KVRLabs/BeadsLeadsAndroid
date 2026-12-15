package com.kvrae.beadsleads.game

enum class Mode { VsCpu, VsPlayer }

sealed interface Result {
    data class Win(val winner: Player, val line: List<Int>) : Result

    /** The same position came up three times */
    data object Draw : Result
}

/** One game. Immutable: [play] returns the next state. */
data class Match(
    val mode: Mode,
    /** CPU level; unused with two players */
    val level: Level = Level.Normal,
    val beads: Beads = Beads(),
    /** Who moves; null before the first move with two players, when either may start, and once the game is over */
    val turn: Player? = if (mode == Mode.VsCpu) Player.One else null,
    val result: Result? = null,
    val moves: Int = 0,
    val last: Move? = null,
    /** How often each position has come up, by [Beads.key] */
    val seen: Map<Int, Int> = emptyMap(),
) {
    val isOver get() = result != null
    val isCpuTurn get() = mode == Mode.VsCpu && turn == Player.Two && !isOver

    fun mayPlay(player: Player) = !isOver && (turn == null || turn == player)

    fun canPlay(move: Move) = mayPlay(ownerOf(move.bead)) && beads.canMove(move)

    fun play(move: Move): Match {
        require(canPlay(move)) { "Illegal move $move in $this" }
        val player = ownerOf(move.bead)
        val next = beads.after(move)
        val key = next.key(player.other)
        val count = (seen[key] ?: 0) + 1
        val line = next.lineOf(player)
        val result = when {
            line != null -> Result.Win(player, line)
            count >= 3 -> Result.Draw
            else -> null
        }
        return copy(
            beads = next,
            turn = if (result == null) player.other else null,
            result = result,
            moves = moves + 1,
            last = move,
            seen = seen + (key to count),
        )
    }
}
