package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonTest {
    @Test
    fun `every lesson starts open and its solution works`() = Lesson.entries.forEach {
        Player.entries.forEach { player -> assertNull("$it", it.start.beads.lineOf(player)) }
        assertTrue("$it", it.start.canPlay(it.solution))
        assertTrue("$it", it.isSolvedBy(it.solution))
        assertEquals("only the win ends the game", it == Lesson.Win, it.start.play(it.solution).isOver)
    }

    @Test
    fun `blocking and winning can be missed`() {
        listOf(Lesson.Block, Lesson.Win).forEach { lesson ->
            assertFalse(lesson.start.beads.movesOf(Player.One).all(lesson::isSolvedBy))
        }
    }

    @Test
    fun `the last lesson takes a power, and each of them can do it`() {
        val start = Lesson.UsePower.start
        assertTrue("no slide is enough", Player.One.beads.flatMap { start.movesOf(it) }.none(Lesson.UsePower::isSolvedBy))
        val solved = start.allMoves(Player.One).filter(Lesson.UsePower::isSolvedBy).map { it.power }.toSet()
        assertEquals(Power.entries.toSet(), solved)
        assertFalse("the wrong bead frozen", Lesson.UsePower.isSolvedBy(Move(3, 0, Power.Freeze)))
    }

    @Test
    fun `the block really is needed`() {
        assertEquals(listOf(0, 1, 2), Lesson.Block.start.beads.spots.let { Beads(it.take(5) + 2) }.lineOf(Player.Two))
    }
}
