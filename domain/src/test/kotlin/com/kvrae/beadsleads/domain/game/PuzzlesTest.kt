package com.kvrae.beadsleads.domain.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzlesTest {
    private val days = 20_000L until 20_000L + 2 * Puzzles.count

    @Test
    fun `the best play wins every puzzle in the moves it says`() = days.forEach { day ->
        val puzzle = Puzzles.of(day)
        var match = puzzle.start
        for (left in puzzle.moves downTo 1) {
            assertEquals("day $day", left, match.movesToWin())
            match = match.play(match.beads.movesOf(Player.One).first(match::isFastest))
            if (left > 1) match = match.play(Cpu.best(match, Player.Two))
        }
        assertEquals("day $day", Player.One, match.winner)
    }

    @Test
    fun `only one first move is right`() = days.forEach { day ->
        val start = Puzzles.of(day).start
        val right = start.beads.movesOf(Player.One).filter(start::isFastest)
        assertEquals("day $day", 1, right.map { start.beads[it.bead] to it.to }.distinct().size)
        assertTrue("day $day", start.beads.movesOf(Player.One).size > right.size)
    }

    /** Players' stars are kept by these places */
    @Test
    fun `the collection has every puzzle once, the shortest first, in an order that stays`() {
        val collection = Puzzles.collection
        assertEquals(Puzzles.count, collection.toSet().size)
        assertEquals(collection.map { it.moves }.sorted(), collection.map { it.moves })
        assertEquals(ORDER, collection.map { it.beads.spots }.hashCode())
    }

    @Test
    fun `all puzzles come up before one returns, turned`() {
        assertEquals(71, Puzzles.count)
        val (first, second) = days.map(Puzzles::of).chunked(Puzzles.count)
        assertEquals(Puzzles.count, first.toSet().size)
        first.zip(second).forEach { (a, b) -> assertNotEquals(a, b) }
    }

    private companion object {
        const val ORDER = 2098510347
    }
}
