package com.kvrae.beadsleads.purchases

import android.app.Application
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.kvrae.beadsleads.di.CurrentActivity
import com.kvrae.beadsleads.domain.ads.Buying
import com.kvrae.beadsleads.domain.ads.Purchases
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * "Remove ads" from Google Play: [product], a one-time product in Play Console. Play gives the money back for a
 * purchase the game hasn't acknowledged within three days, so each look at what's owned acknowledges it if needed.
 */
internal class PlayPurchases(
    app: Application,
    private val product: String,
    private val activities: CurrentActivity,
) : Purchases, PurchasesUpdatedListener {
    private val scope = MainScope()
    private val connecting = Mutex()

    /** Play's answer to the purchase under way */
    private var answer: CompletableDeferred<Pair<BillingResult, List<Purchase>>>? = null

    private val client = BillingClient.newBuilder(app)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override val available = true

    override suspend fun removeAds(): Buying {
        if (!connect()) return Buying.No
        val details = details() ?: return Buying.No
        val activity = activities.now ?: return Buying.No
        val waiting = CompletableDeferred<Pair<BillingResult, List<Purchase>>>().also { answer = it }
        try {
            val opened = client.launchBillingFlow(activity, flow(details))
            val (result, purchases) = if (opened.responseCode == BillingResponseCode.OK) waiting.await() else opened to emptyList()
            return when (result.responseCode) {
                BillingResponseCode.OK -> settle(purchases)
                BillingResponseCode.ITEM_ALREADY_OWNED -> settle(bought())
                else -> Buying.No
            }
        } finally {
            answer = null
        }
    }

    override suspend fun owned() = connect() && settle(bought()) == Buying.Paid

    /** Also called with no purchase under way, when one that was pending gets paid: the menu finds it at the next start */
    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        val list = purchases.orEmpty()
        if (answer?.complete(result to list) != true) scope.launch { settle(list) }
    }

    private suspend fun settle(purchases: List<Purchase>): Buying {
        val ours = purchases.filter { product in it.products }
        val paid = ours.find { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (paid != null) {
            if (!paid.isAcknowledged) acknowledge(paid)
            return Buying.Paid
        }
        return if (ours.any { it.purchaseState == Purchase.PurchaseState.PENDING }) Buying.Pending else Buying.No
    }

    /** If it fails, the next start tries again */
    private suspend fun acknowledge(purchase: Purchase) {
        val done = CompletableDeferred<Unit>()
        client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()) { done.complete(Unit) }
        done.await()
    }

    private suspend fun bought(): List<Purchase> {
        val found = CompletableDeferred<List<Purchase>>()
        val query = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(query) { _, purchases -> found.complete(purchases) }
        return found.await()
    }

    private suspend fun details(): ProductDetails? {
        val found = CompletableDeferred<ProductDetails?>()
        val ours = QueryProductDetailsParams.Product.newBuilder().setProductId(product).setProductType(BillingClient.ProductType.INAPP).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(ours)).build()) { _, result ->
            found.complete(result.productDetailsList.firstOrNull())
        }
        return found.await()
    }

    private fun flow(details: ProductDetails): BillingFlowParams {
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        details.oneTimePurchaseOfferDetails?.offerToken?.takeIf { it.isNotEmpty() }?.let(params::setOfferToken)
        return BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params.build())).build()
    }

    /** One connection at a time; once made, the library makes it again by itself */
    private suspend fun connect(): Boolean = connecting.withLock {
        if (client.isReady) return true
        val connected = CompletableDeferred<Boolean>()
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                connected.complete(result.responseCode == BillingResponseCode.OK)
            }

            override fun onBillingServiceDisconnected() {
                connected.complete(false)
            }
        })
        connected.await()
    }
}
