package com.kvrae.beadsleads.domain.game

/** A position where player one, to move, wins in [moves] moves, starting with the only move that does it */
data class Puzzle(val beads: Beads, val moves: Int) {
    val start = Match(Mode.VsCpu, Level.Hard, beads)
}

/** The moves player one still needs, with the best play on both sides. Only for a match they are winning. */
fun Match.movesToWin() = Solver.value(beads, Player.One)

/** Whether a legal [move] of player one wins as fast as can be: what a puzzle asks for */
fun Match.isFastest(move: Move) = Solver.value(beads.after(move), Player.Two) == -movesToWin()

/** Every puzzle in the game, found in the solved positions */
object Puzzles {
    /** One entry for each puzzle, with all the ways to turn and mirror it */
    private val all: List<List<Puzzle>> by lazy {
        val masks = 0..0x1ff
        masks.filter { it.countOneBits() in 2..3 && !hasLine(it) }.flatMap { me ->
            masks.filter { it and me == 0 && it.countOneBits() in me.countOneBits()..3 && !hasLine(it) }.mapNotNull { puzzle(me, it) }
        }
            .groupBy { puzzle -> SYMMETRIES.minOf { turn -> turned(puzzle.beads, turn).key(Player.One) } }
            .toSortedMap().values.toList()
    }

    /** Every puzzle once, the shortest first. Players keep stars by their place here, so the order has to stay. */
    val collection: List<Puzzle> by lazy { all.map { it.first() }.sortedBy { it.moves } }

    val count get() = all.size

    /** The same puzzle for everyone on a [day], counted from 1970. All of them come up before one returns, turned. */
    fun of(day: Long): Puzzle {
        val ways = all[Math.floorMod(day * STEP, all.size)]
        return ways[Math.floorMod(Math.floorDiv(day, all.size.toLong()), ways.size)]
    }

    private fun puzzle(me: Int, opponent: Int): Puzzle? {
        val moves = Solver.value(me, opponent)
        if (moves < 2) return null
        val puzzle = Puzzle(Beads(spots(me) + spots(opponent)), moves)
        // Beads in the tray are all alike, so two of them going to one point are one move
        val solutions = puzzle.beads.movesOf(Player.One).filter(puzzle.start::isFastest).distinctBy { puzzle.beads[it.bead] to it.to }
        return puzzle.takeIf { solutions.size == 1 }
    }

    private fun spots(mask: Int) = Beads.POINTS.filter { mask has it }.let { it + List(3 - it.size) { Beads.TRAY } }

    private fun turned(beads: Beads, turn: List<Int>) = Beads(beads.spots.map { if (it == Beads.TRAY) it else turn[it] })

    /** Where each point goes: four turns of the board, and the same in the mirror */
    private val SYMMETRIES: List<List<Int>> = run {
        val mirror = Beads.POINTS.map { it / 3 * 3 + 2 - it % 3 }
        val turns = generateSequence(Beads.POINTS.toList()) { turn -> turn.map { it % 3 * 3 + 2 - it / 3 } }.take(4).toList()
        turns + turns.map { turn -> turn.map(mirror::get) }
    }

    /** Puzzles next to each other in the list look alike, so each day jumps ahead. It shares no factor with their number. */
    private const val STEP = 29L
}
