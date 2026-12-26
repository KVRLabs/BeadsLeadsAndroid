package com.kvrae.beadsleads.domain.ads

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The ads of the store the app came from: each store's build brings its own network, and some bring none. Nothing here
 * says which, so the game plays the same with any of them.
 */
interface Ads {
    /** This build has an ad network at all: the GitHub one hasn't */
    val offered: Boolean get() = true

    /** A rewarded ad can be offered now: false without a network, or before one has loaded */
    val canReward: Flow<Boolean>

    /** Plays a rewarded ad. True once it was watched to the end, so the reward is earned. */
    suspend fun reward(): Boolean

    /** Plays an ad between games if one has loaded, and returns once it is closed */
    suspend fun interstitial()

    /** The player must be able to change their ad privacy choices: in the EU, for one */
    val privacyOptions: Flow<Boolean> get() = flowOf(false)

    /** The network's form for those choices, returning once it is closed */
    suspend fun showPrivacyOptions() = Unit
}

/** A build without ads: nothing is offered, and nothing plays */
object NoAds : Ads {
    override val offered = false
    override val canReward: Flow<Boolean> = flowOf(false)
    override suspend fun reward() = false
    override suspend fun interstitial() = Unit
}

/** How buying ended: paid for, still to be paid (in cash at a shop, for one), or not bought */
enum class Buying { Paid, Pending, No }

/** Buying "Remove ads" from the store the app came from */
interface Purchases {
    /** The store sells it here: false in a build without one */
    val available: Boolean

    /** Asks the store to buy it, and says how that ended */
    suspend fun removeAds(): Buying

    /** Whether it was bought before, on this account: after a new install, or on another phone */
    suspend fun owned(): Boolean
}

object NoPurchases : Purchases {
    override val available = false
    override suspend fun removeAds() = Buying.No
    override suspend fun owned() = false
}
