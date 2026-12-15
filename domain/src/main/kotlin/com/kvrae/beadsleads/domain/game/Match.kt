package com.kvrae.beadsleads.domain.game

import kotlin.random.Random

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
    /** Who makes the first move; null with two players, when either may */
    val first: Player? = if (mode == Mode.VsCpu) Player.One else null,
    /** Who moves; null before the first move when either may start, and once the game is over */
    val turn: Player? = first,
    val result: Result? = null,
    /** Every move so far, the first one first */
    val history: List<Move> = emptyList(),
    /** How often each position has come up, by [Beads.key] */
    val seen: Map<Int, Int> = emptyMap(),
    /** The first bead can't go in the center, from where the first player could always win */
    val fairStart: Boolean = false,
) {
    val moves get() = history.size
    val last get() = history.lastOrNull()

    val isOver get() = result != null

    /** Null while the game goes on, and for a draw */
    val winner get() = (result as? Result.Win)?.winner
    val isCpuTurn get() = mode == Mode.VsCpu && turn == Player.Two && !isOver

    fun mayPlay(player: Player) = !isOver && (turn == null || turn == player)

    /** Whether [point] is closed to the first bead */
    fun isClosed(point: Int) = fairStart && moves == 0 && point == Beads.CENTER

    fun canPlay(move: Move) = mayPlay(ownerOf(move.bead)) && !isClosed(move.to) && beads.canMove(move)

    /** Whether [bead] has somewhere to go right now */
    fun canMove(bead: Int) = beads.movesOf(bead).any(::canPlay)

    /** Any legal move, by a random player if nobody has started yet. Only while the game goes on. */
    fun randomMove(random: Random = Random) = beads.movesOf(turn ?: Player.entries.random(random)).filterNot { isClosed(it.to) }.random(random)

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
            history = history + move,
            seen = seen + (key to count),
        )
    }

    /**
     * Takes back the last move; against the CPU, the player's last move and any answer to it.
     * Null when there is nothing to take back, or the game is over.
     */
    fun undo(): Match? {
        val count = if (mode == Mode.VsCpu && turn == Player.One) 2 else 1
        return if (isOver || moves < count) null else replay(mode, level, history.dropLast(count), first, fairStart)
    }

    companion object {
        /** The match after [moves], from an empty board. Fails on an illegal move. */
        fun replay(mode: Mode, level: Level, moves: List<Move>, first: Player? = firstIn(mode, moves), fairStart: Boolean = false) =
            moves.fold(Match(mode, level, first = first, fairStart = fairStart), Match::play)

        fun firstIn(mode: Mode, moves: List<Move>) = when (mode) {
            Mode.VsCpu -> moves.firstOrNull()?.let { ownerOf(it.bead) } ?: Player.One
            Mode.VsPlayer -> null
        }
    }
}
