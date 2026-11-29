package com.athaura.app

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.domain.model.DailyTracking
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The prediction card is the first piece of the paid feature, so it must be visible with real
 * history and honest without it.
 */
@RunWith(AndroidJUnit4::class)
class PredictionCardTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val email = "predict.test@example.com"

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount(name = "Predict Test", email = email, password = "athaura2026")
        TestSeed.login(email, "athaura2026")
        // These tests are about the analysis itself; the free/paid gate has its own suite (PlusGateTest).
        runBlocking {
            com.athaura.app.data.plus.PlusEntitlement.save(
                rule.activity,
                com.athaura.app.data.plus.PlusState(
                    active = true,
                    plan = com.athaura.app.data.plus.PlusPlan.Yearly,
                    verifiedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    @Test
    fun withThreeLoggedPeriodsInsightsShowsARangeNotASingleNumber() {
        // Two complete 28-day cycles: 1 Oct -> 29 Oct -> 26 Nov.
        LocalTrackingStore.replaceAll(
            mapOf(
                LocalDate.of(2026, 10, 1) to periodDay(LocalDate.of(2026, 10, 1)),
                LocalDate.of(2026, 10, 29) to periodDay(LocalDate.of(2026, 10, 29)),
                LocalDate.of(2026, 11, 26) to periodDay(LocalDate.of(2026, 11, 26))
            )
        )

        openInsights()

        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Next cycle length"))
        // Two identical 28-day cycles give a tight range, and the card states where it came from.
        rule.onNodeWithText("27–29 days").assertExists()
        rule.onNodeWithText("From 2 completed cycles.", substring = true).assertExists()
    }

    @Test
    fun withoutCompletedCyclesTheCardDoesNotInventAPrediction() {
        LocalTrackingStore.replaceAll(
            mapOf(LocalDate.of(2026, 11, 26) to periodDay(LocalDate.of(2026, 11, 26)))
        )

        openInsights()

        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Next cycle length"))
        rule.onNodeWithText("Log two full periods and this starts learning your rhythm.")
            .assertExists()
    }

    @Test
    fun aPlantedPatternAppearsWithItsCounts() {
        // Three cycles, cramps logged only on days 20-26 of each: the luteal phase.
        val entries = mutableMapOf<LocalDate, DailyTracking>()
        repeat(3) { index ->
            val start = LocalDate.of(2026, 9, 3).plusDays(index * 28L)
            (1..28).forEach { day ->
                val date = start.plusDays(day - 1L)
                entries[date] = DailyTracking(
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
        LocalTrackingStore.replaceAll(entries)

        openInsights()

        // The list is lazy, so the card has to be scrolled into composition before it exists.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Cramps in your luteal phase"))
        // Counts are pooled across cycles: 7 luteal days × 3 cycles out of 13 × 3 luteal days.
        rule.onNodeWithText("21 of 39 days in this phase", substring = true).assertExists()
    }

    @Test
    fun withoutEnoughCyclesTheScreenSaysWhyInsteadOfInventingAPattern() {
        LocalTrackingStore.replaceAll(
            mapOf(
                LocalDate.of(2026, 11, 20) to periodDay(LocalDate.of(2026, 11, 20)),
                LocalDate.of(2026, 11, 21) to periodDay(LocalDate.of(2026, 11, 21))
            )
        )

        openInsights()

        rule.onNode(hasScrollAction())
            .performScrollToNode(hasText("No pattern yet", substring = true))
        rule.onNodeWithText("You have 0 so far", substring = true).assertExists()
    }

    private fun openInsights() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Insights").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Insights").performClick()
    }

    private fun periodDay(date: LocalDate) = DailyTracking(
        date = date,
        mood = null,
        symptoms = emptyList(),
        menstrualFlow = "Medium",
        painIntensity = null,
        energyLevel = null,
        notes = null
    )
}
