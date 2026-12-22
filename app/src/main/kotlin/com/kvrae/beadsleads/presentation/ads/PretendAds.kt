package com.kvrae.beadsleads.presentation.ads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.ads.Ads
import com.kvrae.beadsleads.domain.ads.Buying
import com.kvrae.beadsleads.domain.ads.Purchases
import com.kvrae.beadsleads.presentation.components.ButtonSize
import com.kvrae.beadsleads.presentation.components.CandyButton
import com.kvrae.beadsleads.presentation.components.Label
import com.kvrae.beadsleads.presentation.components.Note
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.Tone
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * Debug builds' ads and store: a card counts down where an ad would play, and "Remove ads" is free. Every place an ad
 * shows can be tried without a network or an account.
 */
class PretendAds : Ads, Purchases {
    private val _showing = MutableStateFlow<PretendAd?>(null)
    val showing: StateFlow<PretendAd?> = _showing.asStateFlow()
    private var bought = false

    override val canReward = flowOf(true)

    override suspend fun reward() = show(rewarded = true)

    override suspend fun interstitial() {
        show(rewarded = false)
    }

    private suspend fun show(rewarded: Boolean): Boolean {
        val ad = PretendAd(rewarded)
        _showing.value = ad
        return try {
            ad.result.await()
        } finally {
            _showing.value = null
        }
    }

    override val available = true

    override suspend fun removeAds(): Buying {
        bought = true
        return Buying.Paid
    }

    override suspend fun owned() = bought
}

/** An ad on screen: [result] is whether it was watched to the end */
class PretendAd(val rewarded: Boolean) {
    internal val result = CompletableDeferred<Boolean>()
}

/** Over everything, as a real ad would be: a few seconds, then it can be closed */
@Composable
fun PretendAdCard(ad: PretendAd) {
    var left by remember(ad) { mutableIntStateOf(SECONDS) }
    LaunchedEffect(ad) {
        while (left > 0) {
            delay(1000)
            left--
        }
    }
    // Back skips a rewarded ad, which earns nothing, as with a real one
    BackHandler { if (left == 0 || ad.rewarded) ad.result.complete(left == 0) }
    Box(
        Modifier.fillMaxSize().background(Candy.Night).clickable(remember { MutableInteractionSource() }, null) {},
        Alignment.Center,
    ) {
        Column(Modifier.width(300.dp).padding(24.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
            Label(stringResource(R.string.pretend_ad), 28.sp, color = Candy.Cream)
            Note(stringResource(if (ad.rewarded) R.string.pretend_ad_rewarded else R.string.pretend_ad_between), color = Candy.Cream)
            if (left > 0) {
                Label("$left", 44.sp, color = Candy.Yellow)
                if (ad.rewarded) CandyButton(stringResource(R.string.pretend_ad_skip), { ad.result.complete(false) }, Modifier.fillMaxWidth(), Tone.Cream, ButtonSize.Small)
            } else {
                CandyButton(stringResource(R.string.pretend_ad_close), { ad.result.complete(true) }, Modifier.fillMaxWidth(), Tone.Yellow)
            }
        }
    }
}

private const val SECONDS = 3
