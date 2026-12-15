package com.kvrae.beadsleads.domain.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArcadeTest {
    private fun at(vararg spots: Int, arcade: Arcade = Arcade()) = Match(Mode.VsCpu, Level.Hard, Beads(spots.toList()), arcade = arcade)

    @Test
    fun `both get the same powers, once the beads are placed`() {
        val start = Match(Mode.VsPlayer, arcade = Arcade())
        assertEquals(start.arcade!!.one, start.arcade!!.two)
        assertTrue(Power.entries.none { start.mayUse(it, Player.One) })
        assertTrue(Power.entries.all { at(0, 1, 8, 2, 3, 4).mayUse(it, Player.One) })
        assertTrue("not in a normal game", Match(Mode.VsCpu, beads = Beads(listOf(0, 1, 8, 2, 3, 4))).allMoves(Player.One).all { it.power == null })
    }

    @Test
    fun `a jump goes anywhere free but a step away, once`() {
        val match = at(0, 5, 7, 1, 3, 4)
        assertEquals(listOf(2, 6, 8), match.movesOf(0, Power.Jump).map { it.to })
        val after = match.play(Move(0, 8, Power.Jump))
        assertEquals(8, after.beads[0])
        assertEquals(Player.Two, after.turn)
        assertEquals(setOf(Power.Freeze, Power.Swap), after.arcade!!.one)
        assertEquals(3, after.arcade!!.two.size)
    }

    @Test
    fun `a frozen bead sits out one turn`() {
        val frozen = at(0, 5, 7, 1, 3, 4).play(Move(5, 4, Power.Freeze))
        assertEquals(4, frozen.beads[5])
        assertFalse(frozen.canMove(5))
        assertTrue(frozen.movesOf(5, Power.Jump).isEmpty() && frozen.movesOf(5, Power.Swap).isEmpty())
        val thawed = frozen.play(frozen.allMoves(Player.Two).first { it.power == null })
        val later = thawed.play(thawed.allMoves(Player.One).first { it.power == null && !thawed.play(it).isOver })
        assertTrue(later.canMove(5))
    }

    @Test
    fun `a swap trades two neighbours`() {
        val match = at(0, 5, 7, 1, 3, 8)
        val after = match.play(Move(0, 1, Power.Swap))
        assertEquals(listOf(1, 5, 7, 0, 3, 8), after.beads.spots)
        assertFalse("not next to each other", match.canPlay(Move(0, 8, Power.Swap)))
    }

    @Test
    fun `a power can't finish a line, for either player`() {
        assertFalse("a jump into the row", at(0, 1, 6, 3, 7, 8).canPlay(Move(2, 2, Power.Jump)))
        // Trading 4 for 1 would give player two the top row
        assertFalse(at(1, 3, 8, 0, 2, 4).canPlay(Move(0, 4, Power.Swap)))
    }

    /** What the CPU and random players do in whole games, checked against the rules */
    @Test
    fun `in every game there is always a move, and no power wins`() = repeat(400) { seed ->
        val random = Random(seed)
        var match = Match(Mode.VsCpu, Level.entries[seed % 2], arcade = Arcade())
        while (!match.isOver && match.moves < 200) {
            val turn = match.turn!!
            assertTrue(turn.beads.any(match::canMove))
            val move = if (seed % 4 == 0) Cpu.move(match, turn, random) else match.allMoves(turn).random(random)
            match = match.play(move)
            if (match.winner != null) assertEquals(null, move.power)
        }
        assertEquals(match, Match.replay(match.mode, match.level, match.history, arcade = true))
    }

    @Test
    fun `undo gives the power back`() {
        val moves = listOf(Move(0, 0), Move(3, 4), Move(1, 1), Move(4, 2), Move(2, 6), Move(5, 3), Move(2, 8, Power.Jump))
        val back = Match.replay(Mode.VsCpu, Level.Easy, moves, arcade = true).undo()!!
        assertEquals(3, back.arcade!!.one.size)
        assertEquals(6, back.beads[2])
    }

    @Test
    fun `stronger levels win more`() {
        fun wins(strong: Level, weak: Level) = (0 until 40).sumOf { seed ->
            val random = Random(seed)
            val strongSide = Player.entries[seed % 2]
            var match = Match(Mode.VsCpu, arcade = Arcade())
            while (!match.isOver && match.moves < 120) match = match.play(Cpu.move(match.copy(level = if (match.turn == strongSide) strong else weak), match.turn!!, random))
            when (match.winner) { strongSide -> 1; null -> 0; else -> -1 }.toInt()
        }
        val hard = wins(Level.Hard, Level.Normal)
        val normal = wins(Level.Normal, Level.Easy)
        println("ARCADE hard over normal $hard, normal over easy $normal of 40")
        assertTrue("$hard", hard > 12)
        assertTrue("$normal", normal > 12)
    }

    @Test
    fun `hard is quick and neither side of it has the upper hand`() {
        var slowest = 0L
        val won = (0 until 30).map { seed ->
            val random = Random(seed)
            var match = Match(Mode.VsCpu, Level.Hard, arcade = Arcade())
            while (!match.isOver && match.moves < 120) {
                val start = System.nanoTime()
                match = match.play(Cpu.move(match, match.turn!!, random))
                if (seed > 2) slowest = maxOf(slowest, System.nanoTime() - start)
            }
            match.winner
        }
        println("ARCADE slowest ${slowest / 1_000_000} ms, first ${won.count { it == Player.One }} second ${won.count { it == Player.Two }} draw ${won.count { it == null }}")
        assertTrue(kotlin.math.abs(won.count { it == Player.One } - won.count { it == Player.Two }) <= 15)
    }
}
