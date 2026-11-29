package com.athaura.app

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.data.plus.PlusEntitlement
import com.athaura.app.data.plus.PlusPlan
import com.athaura.app.data.plus.PlusState
import com.athaura.app.domain.model.DailyTracking
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The gate is the part users judge hardest, so it has to be exact: a free user must see no analysis
 * (and no decoy numbers), and a Plus user must see it without changing anything else.
 */
@RunWith(AndroidJUnit4::class)
class PlusGateTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val email = "plus.gate@example.com"

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount(name = "Gate Test", email = email, password = "athaura2026")
        TestSeed.login(email, "athaura2026")
        LocalTrackingStore.replaceAll(threeCycles())
        runBlocking { PlusEntitlement.save(rule.activity, PlusState()) }
    }

    @Test
    fun aFreeUserSeesTheOfferInsteadOfTheAnalysis() {
        openInsights()

        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Analysis with Plus").fetchSemanticsNodes().isNotEmpty()
        }
        // No analysis leaks through the gate.
        assertTrue(rule.onAllNodesWithText("Next cycle length").fetchSemanticsNodes().isEmpty())
        assertTrue(rule.onAllNodesWithText("Cramps in your luteal phase").fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText("Rp 19.000 / month").assertExists()
    }

    @Test
    fun turningPlusOnRevealsTheAnalysis() {
        runBlocking {
            PlusEntitlement.save(
                rule.activity,
                PlusState(
                    active = true,
                    plan = PlusPlan.Yearly,
                    verifiedAtMillis = System.currentTimeMillis()
                )
            )
        }

        openInsights()

        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Next cycle length").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Cramps in your luteal phase").assertExists()
        assertTrue(rule.onAllNodesWithText("Analysis with Plus").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theOfferStatesBothPricesAndDoesNotPromiseAPurchaseItCannotTake() {
        openInsights()
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Analysis with Plus").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("See what Plus adds").performClick()

        // The screen eyebrow is uppercased, so wait for a price instead of the label.
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Rp 19.000").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Rp 149.000").assertExists()
        // Billing is not wired yet, so the button must be honestly disabled, not silently dead.
        rule.onNodeWithText("Subscribe").assertIsNotEnabled()
        rule.onNodeWithText("Restore purchase").assertExists()
    }

    @Test
    fun anExpiredVerificationFallsBackToFreeAfterTheGracePeriod() {
        val fifteenDaysAgo = System.currentTimeMillis() - 15L * 24 * 60 * 60 * 1000
        runBlocking {
            PlusEntitlement.save(
                rule.activity,
                PlusState(active = true, plan = PlusPlan.Monthly, verifiedAtMillis = fifteenDaysAgo)
            )
        }

        openInsights()

        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Analysis with Plus").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openInsights() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Insights").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Insights").performClick()
    }

    private fun threeCycles(): Map<LocalDate, DailyTracking> {
        val map = mutableMapOf<LocalDate, DailyTracking>()
        repeat(3) { index ->
            val start = LocalDate.now().minusDays(84).plusDays(index * 28L)
            (1..28).forEach { day ->
                val date = start.plusDays(day - 1L)
                map[date] = DailyTracking(
                    date = date,
                    mood = null,
                    symptoms = if (day in 20..26) listOf("Cramps") else emptyList(),
                    menstrualFlow = if (day <= 5) "Medium" else null,
                    painIntensity = null,
                    energyLevel = null,
                    notes = null
                )
            }
        }
        return map
    }

    private fun assertTrue(condition: Boolean, message: String = "") =
        org.junit.Assert.assertTrue(message, condition)
}
