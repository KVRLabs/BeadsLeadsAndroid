package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Cpu
import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.model.Verdict
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewGameTest {
    private val review = ReviewGame()

    @Test
    fun `a perfect game has nothing to mark`() = runTest {
        var m = Match(Mode.VsCpu, Level.Hard)
        while (!m.isOver) m = m.play(Cpu.best(m, m.turn!!, Random(1)))
        val r = review(m)
        assertEquals(m, r.moves.last().after)
        assertTrue(r.moves.all { it.verdict == Verdict.Good && it.better == null })
    }

    @Test
    fun `not blocking is a blunder, and finishing the line is the better move`() = runTest {
        // One has 0 and 1; Two leaves 2 open, and One takes it
        val r = review(Match.replay(Mode.VsPlayer, Level.Normal, listOf(Move(0, 0), Move(3, 4), Move(1, 1), Move(4, 8), Move(2, 2))))
        assertEquals(Verdict.Blunder, r.moves[3].verdict)
        assertEquals(2, r.moves[3].better!!.to)
        assertEquals(Verdict.Good, r.moves[4].verdict)
        assertEquals(1, r.mistakesOf(Player.Two))
    }

    @Test
    fun `an opening away from the centre is marked`() = runTest {
        val first = review(Match(Mode.VsCpu).play(Move(0, 1))).moves.single()
        assertTrue(first.verdict != Verdict.Good)
        assertEquals(4, first.better!!.to)
    }

    @Test
    fun `a game the cpu started can be reviewed and replayed`() = runTest {
        var m = Match(Mode.VsCpu, Level.Hard, first = Player.Two)
        while (!m.isOver) m = m.play(Cpu.best(m, m.turn!!, Random(2)))
        assertEquals(m, review(m).moves.last().after)
        assertEquals(m, Match.replay(m.mode, m.level, m.history))
    }

    @Test
    fun `every marked move comes with a better legal one`() = runTest {
        repeat(50) { seed ->
            val random = Random(seed)
            var m = Match(Mode.VsCpu, Level.Easy)
            while (!m.isOver) m = m.play(m.randomMove(random))
            var before = review(m).start
            review(m).moves.forEach {
                if (it.verdict != Verdict.Good) assertNotNull(before.play(it.better!!))
                before = it.after
            }
        }
    }
}
