package com.kvrae.beadsleads.di

import android.app.Application
import com.kvrae.beadsleads.domain.ads.NoAds
import com.kvrae.beadsleads.domain.ads.NoPurchases

/** The APK on GitHub releases and the website: no ad network and no store, so no ads, nothing to buy and nowhere to rate it. */
@Suppress("UNUSED_PARAMETER")
internal fun storeServices(application: Application) = StoreServices(NoAds, NoPurchases)
