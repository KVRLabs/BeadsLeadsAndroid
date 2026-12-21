package com.kvrae.beadsleads.domain.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private fun beads(vararg spots: Int) = Beads(spots.toList())

    @Test
    fun `a bead from the tray goes to any free point`() {
        val b = beads(4, -1, -1, 0, -1, -1)
        assertEquals(7, b.movesOf(1).size)
        assertFalse(b.canMove(Move(1, 0)))
        assertTrue("placed beads wait until the tray is empty", b.movesOf(0).isEmpty())
    }

    @Test
    fun `a bead slides to a free neighbour and never jumps`() {
        val b = beads(0, 1, 5, 4, 6, 8)
        assertEquals(listOf(3), b.movesOf(0).map { it.to })
        assertEquals(listOf(2), b.movesOf(1).map { it.to })
        assertFalse("1 to 3 is not on a line", b.canMove(Move(1, 3)))
    }

    @Test
    fun `every line wins`() {
        Beads.LINES.forEach { line -> assertEquals(line, Beads(line + listOf(-1, -1, -1)).lineOf(Player.One)) }
        assertNull(beads(0, 1, 3, 2, 4, 5).lineOf(Player.One))
    }

    @Test
    fun `turns alternate and three in a line ends the game`() {
        var m = Match(Mode.VsPlayer)
        assertTrue(m.mayPlay(Player.One) && m.mayPlay(Player.Two))
        m = m.play(Move(0, 0)).play(Move(3, 3)).play(Move(1, 1)).play(Move(4, 4))
        assertThrows(IllegalArgumentException::class.java) { m.play(Move(5, 5)) }
        m = m.play(Move(2, 2))
        assertEquals(Result.Win(Player.One, listOf(0, 1, 2)), m.result)
        assertNull(m.turn)
        assertFalse(m.mayPlay(Player.Two))
    }

    @Test
    fun `undo takes back the player's move and the cpu's answer`() {
        val start = Match(Mode.VsCpu)
        assertNull(start.undo())
        val mine = start.play(Move(0, 4))
        assertEquals("the cpu is still thinking", start, mine.undo())
        assertEquals(start, mine.play(Move(3, 0)).undo())

        val first = Match(Mode.VsPlayer).play(Move(3, 4))
        assertEquals(first, first.play(Move(0, 0)).undo())
        assertNull("either player may start again", first.undo()!!.turn)
        assertNull("a finished game stays finished", first.copy(result = Result.Draw).undo())
    }

    /** Boxing in all three beads takes three blockers in a line, which has already won. So no rule is needed for it. */
    @Test
    fun `a player always has a move unless the game is won`() {
        var checked = 0
        fun place(spots: List<Int>) {
            if (spots.size < 6) return Beads.POINTS.filter { it !in spots }.forEach { place(spots + it) }
            val b = Beads(spots)
            if (b.lineOf(Player.One) != null || b.lineOf(Player.Two) != null) return
            checked++
            Player.entries.forEach { assertTrue("$it is stuck in $spots", b.movesOf(it).isNotEmpty()) }
        }
        place(emptyList())
        assertTrue(checked > 10_000)
    }

    @Test
    fun `a position seen three times is a draw`() {
        var m = Match(Mode.VsPlayer, beads = beads(0, 5, 7, 2, 3, 8), turn = Player.One)
        val cycle = listOf(Move(0, 1), Move(3, 4), Move(0, 0), Move(3, 2))
        var n = 0
        while (!m.isOver && n < 20) m = m.play(cycle[n++ % 4])
        assertEquals(Result.Draw, m.result)
        assertEquals(9, n)
    }

    @Test
    fun `the first player wins with perfect play by taking the centre`() {
        val value = Solver.value(Beads(), Player.One)
        assertTrue(value > 0)
        val start = Match(Mode.VsCpu, Level.Hard)
        assertEquals(4, Cpu.best(start, Player.One).to)
        repeat(20) { seed ->
            var m = start
            while (!m.isOver) m = m.play(Cpu.best(m, m.turn!!, Random(seed)))
            assertEquals(Player.One, (m.result as Result.Win).winner)
            assertEquals("on player one's nth move", value * 2 - 1, m.moves)
        }
    }

    @Test
    fun `hard keeps every won position won`() {
        repeat(300) { seed ->
            val random = Random(seed)
            var m = Match(Mode.VsCpu, Level.Hard)
            var won = false
            while (!m.isOver) {
                m = if (m.isCpuTurn) {
                    won = won || Solver.value(m.beads, Player.Two) > 0
                    m.play(Cpu.move(m, Player.Two, random))
                } else m.play(m.beads.movesOf(Player.One).random(random))
            }
            if (won) assertEquals(Player.Two, (m.result as Result.Win).winner)
        }
    }

    @Test
    fun `levels get harder`() {
        // Player one plays like the easy CPU: a casual player
        fun cpuWins(level: Level) = (0 until 1000).count { seed ->
            val random = Random(seed)
            var m = Match(Mode.VsCpu, level)
            while (!m.isOver) {
                m = m.play(if (m.isCpuTurn) Cpu.move(m, Player.Two, random) else Cpu.move(m.copy(level = Level.Easy), Player.One, random))
            }
            (m.result as? Result.Win)?.winner == Player.Two
        }
        val (easy, normal, hard) = Level.entries.map(::cpuWins)
        println("CPU wins of 1000: easy $easy, normal $normal, hard $hard")
        assertTrue(easy < normal && normal < hard)
    }

    @Test
    fun `a bead can move on its player's turn when it has somewhere to go`() {
        val placing = Match(Mode.VsPlayer).play(Move(0, 0))
        assertEquals("only the next player's tray", listOf(3, 4, 5), (0..5).filter(placing::canMove))
        // Player one's bead in the corner is boxed in by the other two and the center
        val sliding = Match(Mode.VsCpu, beads = Beads(listOf(0, 1, 5, 3, 4, 8)))
        assertEquals(listOf(1, 2), (0..5).filter(sliding::canMove))
        val won = Match.replay(Mode.VsPlayer, Level.Normal, listOf(Move(0, 0), Move(3, 3), Move(1, 1), Move(4, 4), Move(2, 2)))
        assertEquals(emptyList<Int>(), (0..5).filter(won::canMove))
    }
}
