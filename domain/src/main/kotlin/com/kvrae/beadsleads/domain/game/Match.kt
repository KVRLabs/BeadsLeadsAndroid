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
    /** No player's first bead can go in the center: opening there always wins, and the reply there beats an opening on an edge */
    val fairStart: Boolean = false,
    /** The powers left, in an arcade game */
    val arcade: Arcade? = null,
) {
    val moves get() = history.size
    val last get() = history.lastOrNull()

    val isArcade get() = arcade != null

    val isOver get() = result != null

    /** Null while the game goes on, and for a draw */
    val winner get() = (result as? Result.Win)?.winner
    val isCpuTurn get() = mode == Mode.VsCpu && turn == Player.Two && !isOver

    fun mayPlay(player: Player) = !isOver && (turn == null || turn == player)

    /** Whether [point] is closed to the bead played next: the first of either player */
    fun isClosed(point: Int) = fairStart && moves < 2 && point == Beads.CENTER

    /**
     * What [move] leaves to the opponent, as in [Solver.value]. That one counts on the center as a reply to the opening;
     * with it closed, every opening is a draw.
     */
    internal fun valueAfter(move: Move) = if (fairStart && moves == 0) 0 else Solver.value(beads.after(move), move.player.other)

    fun canPlay(move: Move) = mayPlay(move.player) && when (move.power) {
        null -> !isClosed(move.to) && move.bead != arcade?.frozen && beads.canMove(move)
        else -> canUse(move.power, move)
    }

    private fun canUse(power: Power, move: Move): Boolean {
        if (!mayUse(power, move.player)) return false
        val from = beads[move.bead]
        val fits = when (power) {
            Power.Jump -> move.bead != arcade?.frozen && beads.isFree(move.to) && !beads.isNextTo(from, move.to)
            Power.Swap -> move.bead != arcade?.frozen && beads.isNextTo(from, move.to) && move.player.other.beads.any { beads[it] == move.to }
            // Never so that the opponent can't move at all
            Power.Freeze -> from == move.to && from != Beads.TRAY && !beads.isPlacing(move.player.other) &&
                move.player.other.beads.any { it != move.bead && beads.movesOf(it).isNotEmpty() }
        }
        return fits && !finishesLine(move)
    }

    /** Whether a [move] with a power would end in a line, which powers may not */
    fun finishesLine(move: Move) = beads.after(move).let { next -> Player.entries.any { next.lineOf(it) != null } }

    /** Whether [player] has [power] left and their beads on the board. It may still not fit anywhere. */
    fun mayUse(power: Power, player: Player) = arcade != null && power in arcade[player] && mayPlay(player) && !beads.isPlacing(player)

    /** What can be done with [bead]: normal moves, or those with a [power] */
    fun movesOf(bead: Int, power: Power? = null) = Beads.POINTS.map { Move(bead, it, power) }.filter(::canPlay)

    /** Everything [player] can do, powers too */
    fun allMoves(player: Player) = player.beads.flatMap { movesOf(it) + movesOf(it, Power.Jump) + movesOf(it, Power.Swap) } +
        player.other.beads.flatMap { movesOf(it, Power.Freeze) }

    /** Whether the position has come up before */
    internal val isRepeated get() = (seen[key()] ?: 0) > 1

    private fun key() = beads.key(checkNotNull(turn)) or (arcade?.key ?: 0)

    /** Whether [bead] has somewhere to go right now */
    fun canMove(bead: Int) = movesOf(bead).isNotEmpty()

    /** Any normal move, by a random player if nobody has started yet. Only while the game goes on. */
    fun randomMove(random: Random = Random) = beads.movesOf(turn ?: Player.entries.random(random)).filter(::canPlay).random(random)

    fun play(move: Move): Match {
        require(canPlay(move)) { "Illegal move $move in $this" }
        val player = move.player
        val next = beads.after(move)
        val arcade = arcade?.after(player, move)
        val key = next.key(player.other) or (arcade?.key ?: 0)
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
            arcade = arcade,
        )
    }

    /**
     * Takes back the last move; against the CPU, the player's last move and any answer to it.
     * Null when there is nothing to take back, or the game is over.
     */
    fun undo(): Match? {
        val count = if (mode == Mode.VsCpu && turn == Player.One) 2 else 1
        return if (isOver || moves < count) null else replay(mode, level, history.dropLast(count), first, fairStart, isArcade)
    }

    companion object {
        /** The match after [moves], from an empty board. Fails on an illegal move. */
        fun replay(mode: Mode, level: Level, moves: List<Move>, first: Player? = firstIn(mode, moves), fairStart: Boolean = false, arcade: Boolean = false) =
            moves.fold(Match(mode, level, first = first, fairStart = fairStart, arcade = if (arcade) Arcade() else null), Match::play)

        fun firstIn(mode: Mode, moves: List<Move>) = when (mode) {
            Mode.VsCpu -> moves.firstOrNull()?.player ?: Player.One
            Mode.VsPlayer -> null
        }
    }
}
