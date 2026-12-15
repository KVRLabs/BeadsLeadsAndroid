package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Level
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Result
import com.kvrae.beadsleads.domain.model.Series
import com.kvrae.beadsleads.domain.model.Stats
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordResultTest {
    private class FakeStats : StatsRepository {
        override val stats = MutableStateFlow(Stats())
        override suspend fun update(change: (Stats) -> Stats) = stats.update(change)
    }

    private val repository = FakeStats()
    private val record = RecordResult(repository)
    private fun over(result: Result?, mode: Mode = Mode.VsCpu) = Match(mode, Level.Hard, result = result)
    private fun win(player: Player) = Result.Win(player, listOf(0, 1, 2))

    @Test
    fun `a draw keeps the streak and a loss ends it`() = runTest {
        repeat(2) { record(over(win(Player.One))) }
        record(over(Result.Draw))
        assertEquals(Stats(3, mapOf(Level.Hard to 2), streak = 2, bestStreak = 2), repository.stats.value)
        record(over(win(Player.Two)))
        assertEquals(Stats(4, mapOf(Level.Hard to 2), streak = 0, bestStreak = 2), repository.stats.value)
    }

    @Test
    fun `a match counts once, when its last game is won`() = runTest {
        record(over(win(Player.One)), Series(2, 1, target = 3))
        assertEquals(0, repository.stats.value.matchesWon)
        record(over(win(Player.One)), Series(3, 1, target = 3))
        record(over(win(Player.Two)), Series(1, 3, target = 3))
        assertEquals(1, repository.stats.value.matchesWon)
        assertEquals(3, repository.stats.value.played)
    }

    @Test
    fun `two-player games and unfinished games don't count`() = runTest {
        record(over(win(Player.One), Mode.VsPlayer))
        record(over(null))
        assertEquals(Stats(), repository.stats.value)
    }
}
