package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    @Test
    fun `a missed day ends the streak, a second solution doesn't count`() {
        val two = PuzzleProgress().plus(10, perfect = false).plus(10, perfect = true).plus(11, perfect = true)
        assertEquals(PuzzleProgress(2, 1, 11, 2, 2), two)
        assertEquals("still time today", 2, two.streakOn(12))
        assertEquals(0, two.streakOn(13))
        val later = two.plus(13, perfect = true)
        assertEquals(1, later.streakOn(13))
        assertEquals(2, later.bestStreak)
    }

    @Test
    fun `a match is won by the first to reach its target`() {
        assertNull("single games", Series(9, 3).winner)
        assertFalse(Series(0, 0, target = 3).isHalfway)
        assertTrue(Series(2, 2, target = 3).isHalfway)
        assertEquals(Player.Two, Series(2, 3, target = 3).winner)
        assertFalse(Series(2, 3, target = 3).isHalfway)
    }

    @Test
    fun `every look added in 2_1 is unlocked by one achievement, the first ones are free`() {
        // Not those only ads unlock
        val looks = (BeadColors.entries.drop(4) + Background.entries.drop(4) + BoardStyle.entries.drop(3)).filterNot { it.isExclusive }
        assertEquals(looks.toSet(), Achievement.entries.map { it.reward }.toSet())
        assertEquals(looks.size, Achievement.entries.size)
        looks.forEach { assertNotNull(it.achievement) }
        assertNull(BeadColors.Classic.achievement)
    }

    @Test
    fun `progress stops at the goal`() {
        val stats = Stats(played = 80, wins = mapOf(Level.Easy to 30, Level.Hard to 2), bestStreak = 4)
        fun progress(it: Achievement) = it.progress(stats, PuzzleProgress())
        assertEquals(10, progress(Achievement.TenWins))
        assertEquals(32, progress(Achievement.FiftyWins))
        assertEquals(4, progress(Achievement.WinStreak))
        assertEquals(1, progress(Achievement.BeatHard))
        assertEquals(0, progress(Achievement.PuzzleWeek))
    }
}
