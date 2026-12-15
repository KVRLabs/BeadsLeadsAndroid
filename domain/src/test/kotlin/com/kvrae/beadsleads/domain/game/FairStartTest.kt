package com.kvrae.beadsleads.domain.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FairStartTest {
    private val fair = Match(Mode.VsCpu, Level.Hard, fairStart = true)

    @Test
    fun `only the first bead is kept out of the center`() {
        assertFalse(fair.canPlay(Move(0, 4)))
        assertTrue(fair.copy(fairStart = false).canPlay(Move(0, 4)))
        val next = fair.play(Move(0, 0))
        assertTrue(next.canPlay(Move(3, 4)))
        val back = next.undo()!!
        assertFalse("also after taking the move back", back.canPlay(Move(0, 4)))
    }

    @Test
    fun `nobody opens in the center, the cpu, the timer or a hint`() {
        val cpuFirst = Match(Mode.VsCpu, first = Player.Two, fairStart = true)
        repeat(60) { seed ->
            val random = Random(seed)
            Level.entries.forEach { assertNotEquals(4, Cpu.move(cpuFirst.copy(level = it), Player.Two, random).to) }
            assertNotEquals(4, Cpu.best(fair, Player.One, random).to)
            assertNotEquals(4, Match(Mode.VsPlayer, fairStart = true).randomMove(random).to)
        }
    }

    @Test
    fun `it makes perfect play a draw instead of a win for the first player`() {
        assertTrue(Solver.value(Beads(), Player.One) > 0)
        val replies = fair.beads.movesOf(Player.One).filter(fair::canPlay).map { Solver.value(fair.beads.after(it), Player.Two) }
        assertEquals("the best opening neither wins nor loses", 0, replies.min())
        repeat(5) { seed ->
            var match = fair
            while (!match.isOver) match = match.play(Cpu.best(match, match.turn!!, Random(seed)))
            assertNull(match.winner)
        }
    }
}
