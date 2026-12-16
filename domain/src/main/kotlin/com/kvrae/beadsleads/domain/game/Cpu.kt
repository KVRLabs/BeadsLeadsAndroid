package com.kvrae.beadsleads.domain.game

import kotlin.random.Random

enum class Level {
    Easy, Normal, Hard;

    /** The next level up, null on the last one */
    val harder get() = entries.getOrNull(ordinal + 1)
}

/** Picks moves from the solved game, with mistakes on the easier levels */
object Cpu {
    private class Option(val move: Move, val score: Double, val wins: Boolean, val blunder: Boolean)

    /** A player's legal moves, scored: win fast, lose slow, and set traps among the drawing moves */
    private fun options(match: Match, player: Player, random: Random): List<Option> {
        val beads = match.beads
        val opponent = beads.maskOf(player.other)
        // Tray beads are all alike: only try the first one
        val tray = player.beads.firstOrNull { beads[it] == Beads.TRAY }
        return beads.movesOf(player).filter { (beads[it.bead] != Beads.TRAY || it.bead == tray) && !match.isClosed(it.to) }.map { move ->
            val after = beads.after(move)
            val mine = after.maskOf(player)
            val reply = match.valueAfter(move)
            val wins = hasLine(mine)
            var score = when {
                wins -> 10_000.0
                reply < 0 -> 5_000.0 + reply * 10
                reply > 0 -> -5_000.0 + reply * 10
                else -> threats(mine, opponent) * 40 + (if (move.to == 4) 15 else 0) + random.nextDouble(10.0)
            }
            // Don't walk into a repeated position when something else is as good
            if (after.key(player.other) in match.seen) score -= 25
            Option(move, score, wins, blunder = !wins && reply == 1)
        }
    }

    /** Lines where a player has two points and the third is free */
    private fun threats(mine: Int, opponent: Int) =
        Beads.LINE_MASKS.count { (mine and it).countOneBits() == 2 && opponent and it == 0 }

    /** The best move for the player whose turn it is: what Hard plays, and what the Hint button shows */
    fun best(match: Match, player: Player, random: Random = Random): Move =
        if (match.isArcade) ArcadeCpu.best(match, player, random) else options(match, player, random).maxBy { it.score }.move

    /**
     * Hard never misses a win. Normal plays like it a third of the time, and otherwise picks any move that doesn't
     * lose at once. Easy usually finishes its own lines but often forgets to block.
     */
    fun move(match: Match, player: Player, random: Random = Random): Move {
        if (match.isArcade) return ArcadeCpu.move(match, player, random)
        val options = options(match, player, random)
        val best = options.maxBy { it.score }.move
        val win = options.firstOrNull { it.wins }?.move
        val safe = options.filterNot { it.blunder }
        return when (match.level) {
            Level.Hard -> best
            Level.Normal -> win ?: if (random.nextDouble() < 0.33 || safe.isEmpty()) best else safe.random(random).move
            Level.Easy -> when {
                win != null && random.nextDouble() < 0.85 -> win
                safe.isNotEmpty() && random.nextDouble() < 0.6 -> safe.random(random).move
                else -> options.random(random).move
            }
        }
    }
}
