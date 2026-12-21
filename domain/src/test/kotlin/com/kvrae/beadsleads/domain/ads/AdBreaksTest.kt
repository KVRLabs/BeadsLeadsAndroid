package com.kvrae.beadsleads.domain.ads

import com.kvrae.beadsleads.domain.ads.AdPacing.Companion.EVERY
import com.kvrae.beadsleads.domain.ads.AdPacing.Companion.FREE_GAMES
import com.kvrae.beadsleads.domain.ads.AdPacing.Companion.GAP
import com.kvrae.beadsleads.domain.repository.AdRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBreaksTest {
    private class CountingAds : Ads {
        var shown = 0
        override val canReward: Flow<Boolean> = flowOf(true)
        override suspend fun reward() = true
        override suspend fun interstitial() {
            shown++
        }
    }

    private class FakePacing : AdRepository {
        override val pacing = MutableStateFlow(AdPacing())
        override suspend fun update(change: (AdPacing) -> AdPacing) = pacing.update(change)
    }

    private val later = GAP * 10

    @Test
    fun `not in a player's first games`() {
        assertFalse(AdPacing(gamesSince = EVERY).isDue(played = FREE_GAMES - 1, now = later))
        assertTrue(AdPacing(gamesSince = EVERY).isDue(played = FREE_GAMES, now = later))
    }

    @Test
    fun `at most one in so many games, and so long apart`() {
        assertFalse(AdPacing(gamesSince = EVERY - 1).isDue(played = 50, now = later))
        assertFalse(AdPacing(gamesSince = EVERY, lastAt = later - GAP + 1).isDue(played = 50, now = later))
        assertTrue(AdPacing(gamesSince = EVERY, lastAt = later - GAP).isDue(played = 50, now = later))
    }

    @Test
    fun `never once ads are removed`() {
        assertFalse(AdPacing(adFree = true, gamesSince = 99).isDue(played = 99, now = later))
    }

    @Test
    fun `games finished are counted, and an ad starts the count again`() = runTest {
        val ads = CountingAds()
        val pacing = FakePacing()
        val breaks = AdBreaks(ads, pacing) { later }
        repeat(EVERY) { breaks.gameFinished() }
        assertTrue(breaks.isDue(pacing.pacing.value, played = 20))
        breaks.play()
        assertEquals(1, ads.shown)
        assertEquals(AdPacing(gamesSince = 0, lastAt = later), pacing.pacing.value)
        assertFalse(breaks.isDue(pacing.pacing.value, played = 20))
    }
}
