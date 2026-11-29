package com.athaura.app.data.billing

import android.app.Activity
import com.athaura.app.data.plus.PlusPlan

/** A subscription the user can buy, with the price Play itself reports (localised and taxed). */
data class PurchasablePlan(
    val plan: PlusPlan,
    val productId: String,
    val priceText: String,
    val offerToken: String
)

/**
 * The billing operations the app needs, kept behind an interface so the rest of the app (and the
 * tests) never depend on Play's client directly.
 */
interface PlusBillingGateway {
    suspend fun connect(): Boolean
    suspend fun plans(): List<PurchasablePlan>
    suspend fun launch(activity: Activity, plan: PurchasablePlan): Result<Unit>

    /** Which plan is actually paid for right now, or null when there is none. */
    suspend fun activePlan(): PlusPlan?
}

/** State the offer screen needs, and nothing more. */
sealed interface BillingState {
    data object Idle : BillingState
    data object Connecting : BillingState
    data class Ready(val plans: List<PurchasablePlan>) : BillingState

    /** Play refused, or this build cannot sell anything. The reason is shown to the user verbatim. */
    data class Unavailable(val reason: String) : BillingState
}
