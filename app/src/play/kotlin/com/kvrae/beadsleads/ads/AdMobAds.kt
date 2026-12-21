package com.kvrae.beadsleads.ads

import android.app.Application
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.kvrae.beadsleads.di.AdUnits
import com.kvrae.beadsleads.di.CurrentActivity
import com.kvrae.beadsleads.di.retryDelay
import com.kvrae.beadsleads.domain.ads.Ads
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * AdMob, for Google Play's build. Google's consent form comes first where the law asks for one (the EU, the UK and
 * a few more); no ad is asked for until the player has been asked. Each ad loads ahead, so it shows at once.
 */
internal class AdMobAds(
    private val app: Application,
    private val units: AdUnits,
    private val activities: CurrentActivity,
) : Ads {
    private val scope = MainScope()
    private val consent = UserMessagingPlatform.getConsentInformation(app)
    private var started = false

    private var rewarded: RewardedAd? = null
    private var rewardedFailures = 0
    private var between: InterstitialAd? = null
    private var betweenFailures = 0

    override val canReward = MutableStateFlow(false)
    override val privacyOptions = MutableStateFlow(false)

    init {
        // Asked on an earlier launch: the ads can start loading before the answer is checked again
        if (consent.canRequestAds()) start()
        activities.whenResumed(::askConsent)
    }

    private fun askConsent(activity: android.app.Activity) {
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    privacyOptions.value = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    if (consent.canRequestAds()) start()
                }
            },
            // Offline, say: what was answered before still holds
            { if (consent.canRequestAds()) start() },
        )
    }

    private fun start() {
        if (started) return
        started = true
        // Not aimed at children, and nothing stronger than what a family film shows
        MobileAds.setRequestConfiguration(
            MobileAds.getRequestConfiguration().toBuilder().setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG).build(),
        )
        scope.launch {
            withContext(Dispatchers.IO) { MobileAds.initialize(app) {} }
            loadRewarded()
            loadBetween()
        }
    }

    private fun loadRewarded(wait: Long = 0): Job = scope.launch {
        delay(wait)
        RewardedAd.load(app, units.rewarded, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad
                rewardedFailures = 0
                canReward.value = true
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loadRewarded(retryDelay(rewardedFailures++))
            }
        })
    }

    private fun loadBetween(wait: Long = 0): Job = scope.launch {
        delay(wait)
        InterstitialAd.load(app, units.interstitial, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                between = ad
                betweenFailures = 0
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loadBetween(retryDelay(betweenFailures++))
            }
        })
    }

    override suspend fun reward(): Boolean {
        val ad = rewarded ?: return false
        val activity = activities.now ?: return false
        rewarded = null
        canReward.value = false
        val earned = suspendCancellableCoroutine { done ->
            var earned = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    if (done.isActive) done.resume(earned)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (done.isActive) done.resume(false)
                }
            }
            ad.show(activity) { earned = true }
        }
        loadRewarded()
        return earned
    }

    override suspend fun interstitial() {
        val ad = between ?: return
        val activity = activities.now ?: return
        between = null
        suspendCancellableCoroutine { done ->
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    if (done.isActive) done.resume(Unit)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (done.isActive) done.resume(Unit)
                }
            }
            ad.show(activity)
        }
        loadBetween()
    }

    override suspend fun showPrivacyOptions() {
        val activity = activities.now ?: return
        suspendCancellableCoroutine { done ->
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { if (done.isActive) done.resume(Unit) }
        }
        // They may have said no, or yes now
        if (consent.canRequestAds()) start()
    }
}
