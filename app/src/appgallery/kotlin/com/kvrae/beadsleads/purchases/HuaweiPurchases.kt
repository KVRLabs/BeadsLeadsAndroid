package com.kvrae.beadsleads.purchases

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import com.huawei.hmf.tasks.Task
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapApiException
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.InAppPurchaseData
import com.huawei.hms.iap.entity.OrderStatusCode
import com.huawei.hms.iap.entity.OwnedPurchasesReq
import com.huawei.hms.iap.entity.PurchaseIntentReq
import com.huawei.hms.support.api.client.Status
import com.kvrae.beadsleads.di.CurrentActivity
import com.kvrae.beadsleads.domain.ads.Buying
import com.kvrae.beadsleads.domain.ads.Purchases
import kotlinx.coroutines.CompletableDeferred
import org.json.JSONException

/**
 * "Remove ads" from AppGallery, with Huawei's IAP: [product], a non-consumable product in AppGallery Connect. The
 * app's ID is given here, so the build needs no agconnect-services.json.
 */
internal class HuaweiPurchases(
    app: Application,
    appId: String,
    private val product: String,
    private val activities: CurrentActivity,
) : Purchases {
    private val client = Iap.getIapClient(app, appId)

    /** What Huawei's screen on top of the game answers: null if it was left */
    private var answer: CompletableDeferred<Intent?>? = null

    init {
        // An activity made again under Huawei's screen (the phone was turned, say) gets the answer in the old one's place
        activities.onEachResume { register(it) }
    }

    override val available = true

    override suspend fun removeAds(): Buying {
        if (!signedIn()) return Buying.No
        val request = PurchaseIntentReq().apply {
            productId = product
            priceType = IapClient.PriceType.IN_APP_NONCONSUMABLE
        }
        val screen = client.createPurchaseIntent(request).answer()
        val status = screen.getOrNull()?.status ?: return byCode(screen.code)
        val data = open(status) ?: return ifOwned()
        return byCode(client.parsePurchaseResultInfoFromIntent(data).returnCode)
    }

    /** Asks nothing of the player: without a Huawei account signed in, nothing is owned */
    override suspend fun owned(): Boolean {
        var page: String? = null
        do {
            val request = OwnedPurchasesReq().apply {
                priceType = IapClient.PriceType.IN_APP_NONCONSUMABLE
                continuationToken = page
            }
            val result = client.obtainOwnedPurchases(request).answer().getOrNull() ?: return false
            if (result.inAppPurchaseDataList.orEmpty().any(::isOurs)) return true
            page = result.continuationToken
        } while (!page.isNullOrEmpty())
        return false
    }

    private fun isOurs(data: String) = try {
        InAppPurchaseData(data).let { it.productId == product && it.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED }
    } catch (_: JSONException) {
        false
    }

    private suspend fun byCode(code: Int?) = when (code) {
        OrderStatusCode.ORDER_STATE_SUCCESS -> Buying.Paid
        OrderStatusCode.ORDER_STATE_PENDING -> Buying.Pending
        // Bought before, or it isn't known how it ended: what's owned says
        OrderStatusCode.ORDER_PRODUCT_OWNED, OrderStatusCode.ORDER_STATE_FAILED, OrderStatusCode.ORDER_STATE_DEFAULT_CODE -> ifOwned()
        else -> Buying.No
    }

    private suspend fun ifOwned() = if (owned()) Buying.Paid else Buying.No

    /** Ready to buy: if there's no Huawei account signed in, Huawei's own screen asks for it first */
    private suspend fun signedIn(): Boolean {
        val ready = client.isEnvReady.answer()
        if (ready.isSuccess) return true
        val status = (ready.exceptionOrNull() as? IapApiException)?.status ?: return false
        if (status.statusCode !in ASK_THE_PLAYER || !status.hasResolution()) return false
        open(status)
        return client.isEnvReady.answer().isSuccess
    }

    /** Opens the screen Huawei's answer brings, and waits for it to close */
    private suspend fun open(status: Status): Intent? {
        val activity = activities.now
        if (activity == null || !status.hasResolution()) return null
        val waiting = CompletableDeferred<Intent?>().also { answer = it }
        try {
            (register(activity) ?: return null).launch(status)
            return waiting.await()
        } finally {
            answer = null
        }
    }

    private fun register(activity: Activity): ActivityResultLauncher<Status>? =
        (activity as? ComponentActivity)?.activityResultRegistry?.register(KEY, HuaweiScreen) { answer?.complete(it) }

    private object HuaweiScreen : ActivityResultContract<Status, Intent?>() {
        override fun createIntent(context: Context, input: Status): Intent =
            input.resolution?.let { StartIntentSenderForResult().createIntent(context, IntentSenderRequest.Builder(it).build()) } ?: input.resolutionIntent

        override fun parseResult(resultCode: Int, intent: Intent?) = intent
    }

    private companion object {
        const val KEY = "huawei-iap"
        val ASK_THE_PLAYER = setOf(OrderStatusCode.ORDER_HWID_NOT_LOGIN, OrderStatusCode.ORDER_NOT_ACCEPT_AGREEMENT)

        val Result<*>.code get() = (exceptionOrNull() as? IapApiException)?.statusCode

        suspend fun <T> Task<T>.answer(): Result<T> {
            val done = CompletableDeferred<Result<T>>()
            addOnSuccessListener { done.complete(Result.success(it)) }
            addOnFailureListener { done.complete(Result.failure(it)) }
            return done.await()
        }
    }
}
