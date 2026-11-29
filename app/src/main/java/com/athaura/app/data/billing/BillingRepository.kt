package com.athaura.app.data.billing

import android.app.Activity
import android.content.Context
import com.athaura.app.data.plus.PlusEntitlement
import com.athaura.app.data.plus.PlusPlan
import com.athaura.app.data.plus.PlusState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One place that knows whether the app can sell anything right now.
 *
 * The state is deliberately explicit: offer screen, error text and entitlement all read from here, so
 * the UI can never show a buy button for a product Play does not have.
 */
object BillingRepository {

    private val _state = MutableStateFlow<BillingState>(BillingState.Idle)
    val state: StateFlow<BillingState> = _state.asStateFlow()

    private var gateway: PlusBillingGateway? = null

    /** Swap the transport in tests. Real code goes through [PlayBillingGateway]. */
    fun install(gateway: PlusBillingGateway?) {
        this.gateway = gateway
    }

    private fun gateway(context: Context): PlusBillingGateway =
        gateway ?: PlayBillingGateway(context.applicationContext).also { gateway = it }

    /**
     * Connects, loads the two products and re-reads what the user already owns. Called at startup and
     * from Restore, so a lapsed or refunded subscription drops back to free without reinstalling.
     */
    suspend fun refresh(context: Context) {
        // A billing service that never answers must not hold a screen (or a test) hostage.
        kotlinx.coroutines.withTimeoutOrNull(CONNECT_TIMEOUT_MS) { refreshInner(context) }
            ?: run {
                _state.value = BillingState.Unavailable(
                    "Google Play did not answer in time. Tap Restore to try again."
                )
            }
    }

    private const val CONNECT_TIMEOUT_MS = 8_000L

    private suspend fun refreshInner(context: Context) {
        _state.value = BillingState.Connecting
        val gateway = gateway(context)
        val connected = runCatching { gateway.connect() }.getOrDefault(false)
        if (!connected) {
            _state.value = BillingState.Unavailable(
                "Google Play did not answer. Check your connection, then tap Restore."
            )
            return
        }

        runCatching { gateway.activePlan() }.getOrNull()?.let { plan ->
            PlusEntitlement.save(
                context,
                PlusState(active = true, plan = plan, verifiedAtMillis = System.currentTimeMillis())
            )
        }

        val plans = runCatching { gateway.plans() }.getOrDefault(emptyList())
        _state.value = if (plans.isEmpty()) {
            BillingState.Unavailable(
                "This build cannot sell subscriptions yet: the products are not published in Play."
            )
        } else {
            BillingState.Ready(plans)
        }
    }

    /** Opens Play's payment sheet. The purchase result arrives through the gateway's listener. */
    suspend fun subscribe(activity: Activity, plan: PlusPlan): Result<Unit> {
        val ready = _state.value as? BillingState.Ready
            ?: return Result.failure(IllegalStateException("Play is not ready yet"))
        val purchasable = ready.plans.firstOrNull { it.plan == plan }
            ?: return Result.failure(IllegalStateException("That plan is not available"))
        return gateway(activity).launch(activity, purchasable)
    }

    /** Same check as startup, triggered by the user: re-reads purchases and drops stale entitlements. */
    suspend fun restore(context: Context) {
        val gateway = gateway(context)
        val connected = runCatching { gateway.connect() }.getOrDefault(false)
        if (!connected) {
            _state.value = BillingState.Unavailable("Google Play did not answer. Try again in a moment.")
            return
        }
        val plan = runCatching { gateway.activePlan() }.getOrNull()
        if (plan == null) {
            // Restoring nothing must also clear a stale local entitlement, otherwise "Restore" lies.
            PlusEntitlement.save(context, PlusState())
            _state.value = BillingState.Unavailable("No active Athaura Plus subscription was found.")
        } else {
            PlusEntitlement.save(
                context,
                PlusState(active = true, plan = plan, verifiedAtMillis = System.currentTimeMillis())
            )
            _state.value = BillingState.Ready(runCatching { gateway.plans() }.getOrDefault(emptyList()))
        }
    }
}
