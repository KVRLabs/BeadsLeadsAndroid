package com.kvrae.beadsleads.di

import android.app.Application
import com.kvrae.beadsleads.domain.ads.NoAds
import com.kvrae.beadsleads.domain.ads.NoPurchases

/** AppGallery's build. Huawei's Ads Kit and IAP come in with their own change: until then it shows no ads and sells nothing. */
@Suppress("UNUSED_PARAMETER")
internal fun storeServices(application: Application) = StoreServices(NoAds, NoPurchases)
