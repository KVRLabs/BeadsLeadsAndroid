package com.kvrae.beadsleads.di

import com.kvrae.beadsleads.domain.ads.Ads
import com.kvrae.beadsleads.domain.ads.Purchases
import com.kvrae.beadsleads.domain.rating.NoRating
import com.kvrae.beadsleads.domain.rating.Rating

/**
 * What the store the app came from provides. Each build has its own storeServices(application), in src/<store>/: see
 * the product flavors in build.gradle.kts.
 */
internal class StoreServices(val ads: Ads, val purchases: Purchases, val rating: Rating = NoRating)
