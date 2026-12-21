package com.kvrae.beadsleads.ads

import android.app.Application
import com.huawei.hms.ads.AdListener
import com.huawei.hms.ads.AdParam
import com.huawei.hms.ads.ContentClassification
import com.huawei.hms.ads.HwAds
import com.huawei.hms.ads.InterstitialAd
import com.huawei.hms.ads.NonPersonalizedAd
import com.huawei.hms.ads.RequestOptions
import com.huawei.hms.ads.TagForChild
import com.huawei.hms.ads.reward.Reward
import com.huawei.hms.ads.reward.RewardAd
import com.huawei.hms.ads.reward.RewardAdLoadListener
import com.huawei.hms.ads.reward.RewardAdStatusListener
import com.kvrae.beadsleads.di.AdUnits
import com.kvrae.beadsleads.di.CurrentActivity
import com.kvrae.beadsleads.di.retryDelay
import com.kvrae.beadsleads.domain.ads.Ads
import kotlin.coroutines.resume
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Huawei's Ads Kit, for AppGallery's build. Only ads that aren't personalized are asked for, so there is no consent
 * to ask anywhere. Each ad loads ahead, so it shows at once.
 */
internal class HuaweiAds(
    private val app: Application,
    private val units: AdUnits,
    private val activities: CurrentActivity,
) : Ads {
    private val scope = MainScope()

    private var rewarded: RewardAd? = null
    private var rewardedFailures = 0
    private val between = InterstitialAd(app).apply { adId = units.interstitial }
    private var betweenFailures = 0
    /** Called when the ad between games closes, or fails to show */
    private var betweenDone: (() -> Unit)? = null

    override val canReward = MutableStateFlow(false)

    init {
        HwAds.init(app)
        // Not personalized, not aimed at children, and nothing above what suits ages 7 and up
        HwAds.setRequestOptions(
            RequestOptions.Builder()
                .setNonPersonalizedAd(NonPersonalizedAd.ALLOW_NON_PERSONALIZED)
                .setTagForChildProtection(TagForChild.TAG_FOR_CHILD_PROTECTION_FALSE)
                .setAdContentClassification(ContentClassification.AD_CONTENT_CLASSIFICATION_PI)
                .build(),
        )
        between.adListener = object : AdListener() {
            override fun onAdLoaded() {
                betweenFailures = 0
            }

            override fun onAdFailed(code: Int) {
                // While showing, this means it couldn't: go on with the game
                betweenDone?.invoke() ?: loadBetween(retryDelay(betweenFailures++))
            }

            override fun onAdClosed() {
                betweenDone?.invoke()
            }
        }
        loadRewarded()
        loadBetween()
    }

    private fun loadRewarded(wait: Long = 0): Job = scope.launch {
        delay(wait)
        val ad = RewardAd(app, units.rewarded)
        ad.loadAd(AdParam.Builder().build(), object : RewardAdLoadListener() {
            override fun onRewardedLoaded() {
                rewarded = ad
                rewardedFailures = 0
                canReward.value = true
            }

            override fun onRewardAdFailedToLoad(code: Int) {
                loadRewarded(retryDelay(rewardedFailures++))
            }
        })
    }

    private fun loadBetween(wait: Long = 0): Job = scope.launch {
        delay(wait)
        between.loadAd(AdParam.Builder().build())
    }

    override suspend fun reward(): Boolean {
        val ad = rewarded?.takeIf { it.isLoaded } ?: return false
        val activity = activities.now ?: return false
        rewarded = null
        canReward.value = false
        val earned = suspendCancellableCoroutine { done ->
            var earned = false
            ad.show(activity, object : RewardAdStatusListener() {
                override fun onRewarded(reward: Reward) {
                    earned = true
                }

                override fun onRewardAdClosed() {
                    if (done.isActive) done.resume(earned)
                }

                override fun onRewardAdFailedToShow(code: Int) {
                    if (done.isActive) done.resume(false)
                }
            })
        }
        loadRewarded()
        return earned
    }

    override suspend fun interstitial() {
        if (!between.isLoaded) return
        val activity = activities.now ?: return
        suspendCancellableCoroutine { done ->
            betweenDone = {
                betweenDone = null
                if (done.isActive) done.resume(Unit)
            }
            between.show(activity)
        }
        loadBetween()
    }
}
