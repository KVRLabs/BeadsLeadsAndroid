package com.kvrae.beadsleads.domain.rating

import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Result
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.rating.RatingPacing.Companion.GAP
import com.kvrae.beadsleads.domain.rating.RatingPacing.Companion.TIMES
import com.kvrae.beadsleads.domain.rating.RatingPacing.Companion.WINS
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskForRatingTest {
    private class CountingRating(override val offered: Boolean = true) : Rating {
        var asked = 0
        override suspend fun ask() {
            asked++
        }
    }

    private class FakePacing : RatingRepository {
        override val pacing = MutableStateFlow(RatingPacing())
        override suspend fun update(change: (RatingPacing) -> RatingPacing) = pacing.update(change)
    }

    private class FakeStats(won: Int) : StatsRepository {
        override val stats = MutableStateFlow(Stats(wins = mapOf(Level.Normal to won)))
        override suspend fun update(change: (Stats) -> Stats) = stats.update(change)
    }

    private fun won(by: Player, mode: Mode = Mode.VsCpu) = Match(mode, Level.Normal, result = Result.Win(by, listOf(0, 1, 2)))

    @Test
    fun `not before a few wins, then at most a few times, long apart`() {
        assertFalse(RatingPacing().isDue(won = WINS - 1, now = GAP))
        assertTrue(RatingPacing().isDue(won = WINS, now = 0))
        assertFalse(RatingPacing(asked = 1, lastAt = GAP).isDue(won = 50, now = GAP * 2 - 1))
        assertTrue(RatingPacing(asked = 1, lastAt = GAP).isDue(won = 50, now = GAP * 2))
        assertFalse(RatingPacing(asked = TIMES).isDue(won = 50, now = GAP * 10))
    }

    @Test
    fun `asks after beating the bot, and not again soon`() = runTest {
        val rating = CountingRating()
        val pacing = FakePacing()
        var now = 1_000L
        val ask = AskForRating(rating, pacing, FakeStats(WINS)) { now }
        ask(won(Player.Two))
        ask(won(Player.One, Mode.VsPlayer))
        assertEquals(0, rating.asked)
        ask(won(Player.One))
        assertEquals(1, rating.asked)
        assertEquals(RatingPacing(asked = 1, lastAt = 1_000L), pacing.pacing.value)
        now += GAP - 1
        ask(won(Player.One))
        assertEquals(1, rating.asked)
        now += 1
        ask(won(Player.One))
        assertEquals(2, rating.asked)
    }

    @Test
    fun `a build without ratings never asks`() = runTest {
        val rating = CountingRating(offered = false)
        AskForRating(rating, FakePacing(), FakeStats(WINS)) { 0L }(won(Player.One))
        assertEquals(0, rating.asked)
    }
}
