package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Level
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopTest {
    @Test
    fun `free looks are free, the others have a price`() {
        assertNull(BeadColors.Classic.adPrice)
        assertTrue(BeadColors.Classic.isUnlocked(emptySet(), emptyMap()))
        assertEquals(3, BoardStyle.Rose.adPrice)
        assertEquals(4, BeadColors.Galaxy.adPrice)
    }

    @Test
    fun `a look of an achievement unlocks by playing, or with ads`() {
        assertFalse(BoardStyle.Rose.isUnlocked(emptySet(), mapOf(BoardStyle.Rose to 2)))
        assertTrue(BoardStyle.Rose.isUnlocked(setOf(Achievement.FirstWin), emptyMap()))
        assertTrue(BoardStyle.Rose.isUnlocked(emptySet(), mapOf(BoardStyle.Rose to 3)))
    }

    @Test
    fun `an exclusive look only with ads, and no achievement gives one`() {
        assertTrue(EXCLUSIVE.none { look -> Achievement.entries.any { it.reward == look } })
        assertFalse(BeadColors.Galaxy.isUnlocked(Achievement.entries.toSet(), mapOf(BeadColors.Galaxy to 3)))
        assertTrue(BeadColors.Galaxy.isUnlocked(emptySet(), mapOf(BeadColors.Galaxy to 4)))
    }

    @Test
    fun `every look has its own key`() {
        assertEquals(LOOKS.size, LOOKS.map { it.key }.toSet().size)
        assertEquals("BoardStyle.Neon", BoardStyle.Neon.key)
    }

    @Test
    fun `each exclusive look has its challenge, which unlocks it as its ads would`() {
        assertEquals(EXCLUSIVE, Challenge.entries.map { it.look }.toSet())
        val galaxy = BeadColors.Galaxy.challenge!!
        assertFalse(galaxy.isReached(Stats(wins = mapOf(Level.Easy to 24)), PuzzleProgress()))
        assertTrue(galaxy.isReached(Stats(wins = mapOf(Level.Easy to 20, Level.Hard to 5)), PuzzleProgress()))
        assertEquals(25, galaxy.progress(Stats(wins = mapOf(Level.Easy to 40)), PuzzleProgress()))
        assertTrue(BeadColors.Galaxy.isUnlocked(emptySet(), mapOf(BeadColors.Galaxy to galaxy.unlocks)))
        assertNull(BoardStyle.Rose.challenge)
    }
}
