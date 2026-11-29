package com.athaura.app.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.athaura.app.data.plus.PlusEntitlement
import com.athaura.app.data.plus.PlusPlan
import com.athaura.app.data.plus.PlusState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Play's own billing, wrapped to the small surface the app needs.
 *
 * The entitlement is whatever Play says it is: every launch queries current purchases, and a finished
 * purchase is acknowledged immediately (Play refunds anything unacknowledged after three days).
 */
class PlayBillingGateway(private val context: Context) : PlusBillingGateway {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val listener = PurchasesUpdatedListener { result, purchases ->
        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            purchases?.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                ?.forEach { purchase ->
                    scope.launch { record(purchase) }
                }
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(listener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    override suspend fun connect(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) {
                        continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    // The next call reconnects; nothing to report here.
                }
            })
        }
    }

    override suspend fun plans(): List<PurchasablePlan> {
        val request = QueryProductDetailsParams.newBuilder()
            .setProductList(
                PRODUCT_IDS.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                }
            )
            .build()

        val response = suspendCancellableCoroutine<Pair<BillingResult, List<ProductDetails>>> { c ->
            client.queryProductDetailsAsync(request) { result, details ->
                if (c.isActive) c.resume(result to details)
            }
        }
        if (response.first.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()

        return response.second.mapNotNull { details ->
            val offer = details.subscriptionOfferDetails?.firstOrNull() ?: return@mapNotNull null
            val plan = when (details.productId) {
                MONTHLY_ID -> PlusPlan.Monthly
                YEARLY_ID -> PlusPlan.Yearly
                else -> return@mapNotNull null
            }
            PurchasablePlan(
                plan = plan,
                productId = details.productId,
                priceText = offer.pricingPhases.pricingPhaseList.firstOrNull()?.formattedPrice ?: "",
                offerToken = offer.offerToken
            )
        }
    }

    override suspend fun launch(activity: Activity, plan: PurchasablePlan): Result<Unit> {
        val detailsRequest = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(plan.productId)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            )
            .build()

        val details = suspendCancellableCoroutine<ProductDetails?> { c ->
            client.queryProductDetailsAsync(detailsRequest) { result, list ->
                val found = if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    list.firstOrNull()
                } else {
                    null
                }
                if (c.isActive) c.resume(found)
            }
        } ?: return Result.failure(IllegalStateException("Product ${plan.productId} not found in Play"))

        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(plan.offerToken)
                        .build()
                )
            )
            .build()

        val result = client.launchBillingFlow(activity, params)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Play returned ${result.responseCode}: ${result.debugMessage}"))
        }
    }

    override suspend fun activePlan(): PlusPlan? {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val response = suspendCancellableCoroutine<Pair<BillingResult, List<Purchase>>> { c ->
            client.queryPurchasesAsync(params) { result, purchases ->
                if (c.isActive) c.resume(result to purchases)
            }
        }
        if (response.first.responseCode != BillingClient.BillingResponseCode.OK) return null
        val active = response.second.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED && it.products.any { id -> id in PRODUCT_IDS }
        } ?: return null
        return active.products.firstOrNull()?.let { productId -> planFor(productId) }
    }

    /** Acknowledges and stores the plan. Play will refund an unacknowledged purchase. */
    private suspend fun record(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            suspendCancellableCoroutine<BillingResult> { c ->
                client.acknowledgePurchase(params) { result -> if (c.isActive) c.resume(result) }
            }
        }
        val plan = purchase.products.firstOrNull()?.let(::planFor) ?: return
        PlusEntitlement.save(
            context,
            PlusState(
                active = true,
                plan = plan,
                verifiedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun planFor(productId: String): PlusPlan? = when (productId) {
        MONTHLY_ID -> PlusPlan.Monthly
        YEARLY_ID -> PlusPlan.Yearly
        else -> null
    }

    companion object {
        const val MONTHLY_ID = "athaura_plus_monthly"
        const val YEARLY_ID = "athaura_plus_yearly"
        val PRODUCT_IDS = listOf(MONTHLY_ID, YEARLY_ID)
    }
}
