package com.kvrae.beadsleads.domain.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * The CPU in an arcade game. With powers there are millions of positions, too many to solve on a phone, so it looks
 * ahead instead. Once nobody has powers left, [Solver] knows the rest.
 */
internal object ArcadeCpu {
    private const val WIN = 10_000

    /** Positions looked at before it settles for how deep it got: well under a second on a phone */
    private const val BUDGET = 150_000
    private const val DEEPEST = 8

    private class Counter(var nodes: Int = 0)

    fun best(match: Match, player: Player, random: Random): Move {
        val counter = Counter()
        var ranked = rank(match, player, 1, counter)
        for (depth in 2..DEEPEST) {
            // A deeper look costs about ten times as much as all before it
            if (counter.nodes * 10 > BUDGET || abs(ranked.first().second) > WIN / 2) break
            ranked = rank(match, player, depth, counter)
        }
        return top(ranked, random)
    }

    /** Easy sees its own wins most of the time and little else, Normal one answer ahead, with a slip now and then */
    fun move(match: Match, player: Player, random: Random): Move {
        val easy = match.level == Level.Easy
        if (match.level == Level.Hard) return best(match, player, random)
        val ranked = rank(match, player, if (easy) 1 else 2, Counter())
        if (ranked.first().second > WIN / 2 && (!easy || random.nextDouble() < 0.85)) return ranked.first().first
        if (random.nextDouble() < if (easy) 0.35 else 0.75) return top(ranked, random)
        // Not a slip that loses at once, except on Easy, and no power thrown away
        val calm = ranked.filter { (move, score) -> move.power == null && (easy || score > -WIN / 2) }
        return (calm.ifEmpty { ranked }).random(random).first
    }

    /** One of the moves about as good as the best one, so games differ */
    private fun top(ranked: List<Pair<Move, Int>>, random: Random): Move {
        val best = ranked.first().second
        return ranked.takeWhile { it.second == best }.random(random).first
    }

    /** Every move with its value [depth] moves on, the best first */
    private fun rank(match: Match, player: Player, depth: Int, counter: Counter): List<Pair<Move, Int>> =
        match.allMoves(player).map { move ->
            val next = match.play(move)
            val score = when {
                next.winner == player -> WIN
                next.isOver -> 0
                else -> {
                    val arcade = checkNotNull(next.arcade)
                    val frozen = arcade.frozen?.let { next.beads[it] } ?: NONE
                    val value = -search(
                        next.beads.maskOf(player.other), next.beads.maskOf(player),
                        Arcade.bits(arcade[player.other]), Arcade.bits(arcade[player]), frozen, depth - 1, -WIN, WIN, counter,
                    )
                    // Nearer wins first, and no walking in circles when something else is as good
                    if (abs(value) > WIN / 2) value - (if (value > 0) 1 else -1) else if (next.isRepeated) value - 15 else value
                }
            }
            move to score
        }.sortedByDescending { it.second }

    private const val NONE = -1
    private const val ALL = 0x1ff

    /** The value for the player to move, with their points in [me], their powers in [mine] and their [frozen] point */
    private fun search(me: Int, op: Int, mine: Int, theirs: Int, frozen: Int, depth: Int, low: Int, high: Int, counter: Counter): Int {
        counter.nodes++
        if (mine == 0 && theirs == 0 && frozen == NONE) {
            val value = Solver.value(me, op)
            return if (value == 0) 0 else if (value > 0) WIN - value else -WIN - value
        }
        if (depth == 0) return judge(me, op, mine, theirs)
        var best = -WIN
        /** True once the rest can't matter */
        fun look(nextMe: Int, nextOp: Int, left: Int, freeze: Int): Boolean {
            val value = -search(nextOp, nextMe, theirs, left, freeze, depth - 1, -high, -maxOf(low, best), counter)
            best = maxOf(best, if (abs(value) > WIN / 2) value - (if (value > 0) 1 else -1) else value)
            return best >= high
        }

        val free = ALL and (me or op).inv()
        val placing = me.countOneBits() < 3
        // A win first: there is nothing to look at after it
        eachStep(me, free, frozen, placing) { if (hasLine(it)) return WIN }
        eachStep(me, free, frozen, placing) { if (look(it, op, mine, NONE)) return best }
        if (placing || mine == 0) return best

        for (from in Beads.POINTS) {
            if (!(me has from) || from == frozen) continue
            val rest = me and (1 shl from).inv()
            for (to in Beads.POINTS) {
                val next = rest or (1 shl to)
                if (Beads.ADJACENT[from] has to) {
                    if (op has to && mine has Power.Swap.ordinal) {
                        val other = (op and (1 shl to).inv()) or (1 shl from)
                        if (!hasLine(next) && !hasLine(other) && look(next, other, mine and (1 shl Power.Swap.ordinal).inv(), NONE)) return best
                    }
                } else if (free has to && mine has Power.Jump.ordinal) {
                    if (!hasLine(next) && look(next, op, mine and (1 shl Power.Jump.ordinal).inv(), NONE)) return best
                }
            }
        }
        if (mine has Power.Freeze.ordinal && op.countOneBits() == 3) {
            for (point in Beads.POINTS) {
                if (op has point && canStep(op, free, except = point) && look(me, op, mine and (1 shl Power.Freeze.ordinal).inv(), point)) return best
            }
        }
        return best
    }

    private inline fun eachStep(me: Int, free: Int, frozen: Int, placing: Boolean, found: (Int) -> Unit) {
        for (to in Beads.POINTS) {
            if (!(free has to)) continue
            if (placing) found(me or (1 shl to))
            else for (from in Beads.POINTS) {
                if (me has from && from != frozen && Beads.ADJACENT[from] has to) found((me and (1 shl from).inv()) or (1 shl to))
            }
        }
    }

    private fun canStep(me: Int, free: Int, except: Int) = Beads.POINTS.any { it != except && me has it && Beads.ADJACENT[it] and free != 0 }

    /** Lines in reach, the center, and powers kept for later */
    private fun judge(me: Int, op: Int, mine: Int, theirs: Int): Int {
        fun side(me: Int, op: Int, powers: Int) =
            Beads.LINE_MASKS.count { (me and it).countOneBits() == 2 && op and it == 0 } * 20 + (if (me has Beads.CENTER) 12 else 0) + powers.countOneBits() * 14
        return side(me, op, mine) - side(op, me, theirs)
    }
}
