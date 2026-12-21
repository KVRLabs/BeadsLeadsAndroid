package com.kvrae.beadsleads.di

/** A network's two ad units: the rewarded one, for an undo, a hint or a look, and the one between games */
internal class AdUnits(val rewarded: String, val interstitial: String) {
    /** Release builds without their real units show no ads at all, rather than test ones */
    val set get() = rewarded.isNotBlank() && interstitial.isNotBlank()
}

/** Waits after a failed load: longer each time, up to five minutes */
internal fun retryDelay(failures: Int) = (10_000L shl failures.coerceAtMost(5)).coerceAtMost(300_000L)
