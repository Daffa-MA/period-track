package com.athaura.app

import android.app.Activity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.athaura.app.data.billing.BillingRepository
import com.athaura.app.data.billing.BillingState
import com.athaura.app.data.billing.PlusBillingGateway
import com.athaura.app.data.billing.PurchasablePlan
import com.athaura.app.data.plus.PlusEntitlement
import com.athaura.app.data.plus.PlusPlan
import com.athaura.app.data.plus.PlusState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Play itself cannot run in a test, so the transport is replaced. What is verified here is the part
 * that actually broke before: the screen only offers a purchase when Play reported products, and a
 * tap reaches the gateway with the right plan.
 */
@RunWith(AndroidJUnit4::class)
class PlusBillingTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val email = "billing.test@example.com"

    private class FakeGateway(
        private val plans: List<PurchasablePlan>,
        private val ownedPlan: PlusPlan? = null
    ) : PlusBillingGateway {
        var launched: PurchasablePlan? = null
        override suspend fun connect() = true
        override suspend fun plans() = plans
        override suspend fun launch(activity: Activity, plan: PurchasablePlan): Result<Unit> {
            launched = plan
            return Result.success(Unit)
        }

        override suspend fun activePlan(): PlusPlan? = ownedPlan
    }

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount(name = "Billing Test", email = email, password = "athaura2026")
        TestSeed.login(email, "athaura2026")
        runBlocking { PlusEntitlement.save(rule.activity, PlusState()) }
        // Insights shows the offer only once there is data to analyse, so seed a few logged days.
        com.athaura.app.data.local.LocalTrackingStore.replaceAll(
            mapOf(
                java.time.LocalDate.now() to com.athaura.app.domain.model.DailyTracking(
                    date = java.time.LocalDate.now(),
                    mood = "Calm",
                    symptoms = listOf("Cramps"),
                    menstrualFlow = "Medium",
                    painIntensity = 2,
                    energyLevel = 3,
                    notes = null
                )
            )
        )
    }

    @After
    fun cleanUp() {
        BillingRepository.install(null)
    }

    @Test
    fun withoutPublishedProductsTheOfferIsHonestlyDisabled() {
        BillingRepository.install(FakeGateway(plans = emptyList()))
        runBlocking { BillingRepository.refresh(rule.activity) }

        openPlusScreen()

        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Subscribe"))
        rule.onNodeWithText("Subscribe").assertIsNotEnabled()
        rule.onNodeWithText("the products are not published in Play", substring = true).assertExists()
    }

    @Test
    fun playPricesReplaceTheFallbackAndSubscribeBecomesAvailable() {
        BillingRepository.install(
            FakeGateway(
                plans = listOf(
                    PurchasablePlan(PlusPlan.Monthly, "athaura_plus_monthly", "Rp 21.500", "offer-m"),
                    PurchasablePlan(PlusPlan.Yearly, "athaura_plus_yearly", "Rp 165.000", "offer-y")
                )
            )
        )
        runBlocking { BillingRepository.refresh(rule.activity) }

        openPlusScreen()

        // The price Play reports wins over the list price baked into the app.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Rp 165.000"))
        rule.onNodeWithText("Rp 165.000").assertExists()
        rule.onNodeWithText("Rp 21.500").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Subscribe"))
        rule.onNodeWithText("Subscribe").assertIsEnabled()
    }

    @Test
    fun tappingSubscribeAsksPlayForTheYearlyPlan() = runBlocking {
        val gateway = FakeGateway(
            plans = listOf(
                PurchasablePlan(PlusPlan.Monthly, "athaura_plus_monthly", "Rp 21.500", "offer-m"),
                PurchasablePlan(PlusPlan.Yearly, "athaura_plus_yearly", "Rp 165.000", "offer-y")
            )
        )
        BillingRepository.install(gateway)
        BillingRepository.refresh(rule.activity)

        openPlusScreen()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Subscribe"))
        rule.onNodeWithText("Subscribe").performClick()
        rule.waitForIdle()

        rule.waitUntil(5_000) { gateway.launched != null }
        assertEquals(PlusPlan.Yearly, gateway.launched?.plan)
    }

    @Test
    fun restoreClearsAStaleEntitlementWhenPlayReportsNothing() {
        runBlocking {
            PlusEntitlement.save(
                rule.activity,
                PlusState(active = true, plan = PlusPlan.Monthly, verifiedAtMillis = System.currentTimeMillis())
            )
        }
        BillingRepository.install(FakeGateway(plans = emptyList(), ownedPlan = null))

        runBlocking { BillingRepository.restore(rule.activity) }

        assertEquals(false, PlusEntitlement.isPlus())
        assertEquals(
            true,
            (BillingRepository.state.value as? BillingState.Unavailable)?.reason
                ?.contains("No active Athaura Plus", ignoreCase = true) == true
        )
    }

    @Test
    fun restoreKeepsThePlanPlayConfirms() {
        BillingRepository.install(FakeGateway(plans = emptyList(), ownedPlan = PlusPlan.Yearly))
        runBlocking { BillingRepository.restore(rule.activity) }

        assertEquals(true, PlusEntitlement.isPlus())
        assertEquals(PlusPlan.Yearly, PlusEntitlement.current().plan)
    }

    private fun openPlusScreen() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Insights").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Insights").performClick()
        // The offer sits below the stats: the lazy list has to reach it before it exists at all.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("See what Plus adds"))
        rule.onNodeWithText("See what Plus adds").performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Cancel any time in Google Play.").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
