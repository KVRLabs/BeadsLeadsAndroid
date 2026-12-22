package com.kvrae.beadsleads.di

import android.app.Application
import com.kvrae.beadsleads.BuildConfig
import com.kvrae.beadsleads.ads.AdMobAds
import com.kvrae.beadsleads.domain.ads.NoAds
import com.kvrae.beadsleads.domain.ads.NoPurchases
import com.kvrae.beadsleads.domain.rating.NoRating
import com.kvrae.beadsleads.purchases.PlayPurchases
import com.kvrae.beadsleads.rating.PlayRating

/**
 * Google Play's build: AdMob, with Google's test units in debug builds and the real ones in release builds (see
 * app/build.gradle.kts), and Play's in-app review when the build's RATING_PROMPT flag is on.
 * Play Billing sells "Remove ads" once the build knows its product, and only where there are ads to remove.
 */
internal fun storeServices(application: Application): StoreServices {
    val activities = CurrentActivity(application)
    val units = if (BuildConfig.DEBUG) TEST_UNITS else AdUnits(BuildConfig.REWARDED_AD, BuildConfig.INTERSTITIAL_AD)
    return StoreServices(
        ads = if (units.set) AdMobAds(application, units, activities) else NoAds,
        purchases = if (units.set && BuildConfig.REMOVE_ADS.isNotBlank()) PlayPurchases(application, BuildConfig.REMOVE_ADS, activities) else NoPurchases,
        rating = if (BuildConfig.RATING_PROMPT) PlayRating(application, activities) else NoRating,
    )
}

/** Google's test units: real ads from AdMob, marked as tests, that pay nothing */
private val TEST_UNITS = AdUnits("ca-app-pub-3940256099942544/5224354917", "ca-app-pub-3940256099942544/1033173712")
