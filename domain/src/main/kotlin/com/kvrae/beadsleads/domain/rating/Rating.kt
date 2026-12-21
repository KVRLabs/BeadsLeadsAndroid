package com.kvrae.beadsleads.domain.rating

import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** The store's own way to rate the app without leaving it */
interface Rating {
    /** This build asks for ratings: its store has a way, and the build flag is on */
    val offered: Boolean get() = true

    /** Shows the store's card. The store decides whether it really shows, and says nothing of what was given. */
    suspend fun ask()
}

/** A build that never asks */
object NoRating : Rating {
    override val offered = false
    override suspend fun ask() = Unit
}

/** When the game last asked, and how often it has */
data class RatingPacing(val asked: Int = 0, val lastAt: Long = 0L) {
    /** After enough wins to like the game, a few times at most, and long apart */
    fun isDue(won: Int, now: Long) = won >= WINS && asked < TIMES && (asked == 0 || now - lastAt >= GAP)

    companion object {
        const val WINS = 5
        const val TIMES = 3
        const val GAP = 60L * 24 * 60 * 60 * 1000
    }
}

interface RatingRepository {
    val pacing: Flow<RatingPacing>
    suspend fun update(change: (RatingPacing) -> RatingPacing)
}

/** Asks for a rating right after the player beats the bot, while they're pleased: see [RatingPacing] */
class AskForRating(
    private val rating: Rating,
    private val repository: RatingRepository,
    private val stats: StatsRepository,
    private val clock: () -> Long,
) {
    suspend operator fun invoke(match: Match) {
        if (!rating.offered || match.mode != Mode.VsCpu || match.winner != Player.One) return
        val now = clock()
        if (!repository.pacing.first().isDue(stats.stats.first().won, now)) return
        repository.update { it.copy(asked = it.asked + 1, lastAt = now) }
        rating.ask()
    }
}
