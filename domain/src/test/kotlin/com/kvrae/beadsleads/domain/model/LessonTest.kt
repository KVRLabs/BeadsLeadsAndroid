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
    fun `there is a lesson for each power, and only that power solves it`() {
        val lessons = Lesson.entries.filter { it.solution.power != null }
        assertEquals(Power.entries, lessons.map { it.solution.power })
        lessons.forEach { lesson ->
            val solved = lesson.start.allMoves(Player.One).filter(lesson::isSolvedBy)
            assertEquals("$lesson", setOf(lesson.solution.power), solved.map { it.power }.toSet())
            assertTrue("$lesson: the line is really coming", Player.Two.beads.any { bead ->
                lesson.start.beads.movesOf(Player.Two).any { it.bead == bead && lesson.start.finishesLine(it) }
            })
        }
    }

    @Test
    fun `freezing the wrong bead doesn't stop the line`() {
        assertTrue(Lesson.Freeze.start.canPlay(Move(3, 5, Power.Freeze)))
        assertFalse(Lesson.Freeze.isSolvedBy(Move(3, 5, Power.Freeze)))
    }

    @Test
    fun `the block really is needed`() {
        assertEquals(listOf(0, 1, 2), Lesson.Block.start.beads.spots.let { Beads(it.take(5) + 2) }.lineOf(Player.Two))
    }
}
