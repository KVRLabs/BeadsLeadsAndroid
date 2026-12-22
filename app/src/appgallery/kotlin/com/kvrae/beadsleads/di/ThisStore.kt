package com.kvrae.beadsleads.di

import android.app.Application
import com.kvrae.beadsleads.BuildConfig
import com.kvrae.beadsleads.ads.HuaweiAds
import com.kvrae.beadsleads.domain.ads.NoAds
import com.kvrae.beadsleads.domain.ads.NoPurchases
import com.kvrae.beadsleads.domain.rating.NoRating
import com.kvrae.beadsleads.purchases.HuaweiPurchases
import com.kvrae.beadsleads.rating.AppGalleryRating

/**
 * AppGallery's build: Huawei's Ads Kit, with Huawei's test units in debug builds and the real ones in release builds
 * (see app/build.gradle.kts), and AppGallery's in-app comments when the build's RATING_PROMPT flag is on.
 * Huawei's IAP sells "Remove ads" once the build knows its product, and only where there are ads to remove.
 */
internal fun storeServices(application: Application): StoreServices {
    val activities = CurrentActivity(application)
    val units = if (BuildConfig.DEBUG) TEST_UNITS else AdUnits(BuildConfig.REWARDED_AD, BuildConfig.INTERSTITIAL_AD)
    return StoreServices(
        ads = if (units.set) HuaweiAds(application, units, activities) else NoAds,
        purchases = if (units.set && BuildConfig.REMOVE_ADS.isNotBlank()) HuaweiPurchases(application, APP_ID, BuildConfig.REMOVE_ADS, activities) else NoPurchases,
        rating = if (BuildConfig.RATING_PROMPT) AppGalleryRating(activities) else NoRating,
    )
}

/** The game's ID in AppGallery Connect */
private const val APP_ID = "120296817"

/** Huawei's test units: a rewarded video and a video between games, marked as tests */
private val TEST_UNITS = AdUnits("testx9dtjwj8hp", "testb4znbuh3n2")
