package com.kvrae.beadsleads.domain.ads

import com.kvrae.beadsleads.domain.repository.AdRepository

/** What decides an ad between games: kept between launches */
data class AdPacing(
    /** "Remove ads" was bought */
    val adFree: Boolean = false,
    /** Games finished since the last ad between games */
    val gamesSince: Int = 0,
    /** When that ad was, in milliseconds since 1970; 0 before the first */
    val lastAt: Long = 0,
) {
    /**
     * Rarely: never once ads are removed, nor in a player's first games, then at most one in [EVERY] games and
     * [GAP] milliseconds apart. [played] is every game the player has finished; [now] the time.
     */
    fun isDue(played: Int, now: Long) = !adFree && played >= FREE_GAMES && gamesSince >= EVERY && now - lastAt >= GAP

    companion object {
        const val FREE_GAMES = 5
        const val EVERY = 3
        const val GAP = 4 * 60 * 1000L
    }
}

/**
 * Ads between games: counted as games end, played before the next one. [isDue] answers at once from the [pacing] last
 * read, so a game starts again without a wait when no ad is due.
 */
class AdBreaks(private val ads: Ads, private val repository: AdRepository, private val clock: () -> Long) {
    val pacing get() = repository.pacing

    suspend fun gameFinished() = repository.update { it.copy(gamesSince = it.gamesSince + 1) }

    fun isDue(pacing: AdPacing, played: Int) = pacing.isDue(played, clock())

    /** Plays one now, and starts the count again. Returns once it's closed. */
    suspend fun play() {
        repository.update { it.copy(gamesSince = 0, lastAt = clock()) }
        ads.interstitial()
    }
}
