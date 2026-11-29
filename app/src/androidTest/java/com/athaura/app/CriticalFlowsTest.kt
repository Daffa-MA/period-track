package com.athaura.app

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A brand-new account must see the setup steps, and cannot finish them without a real start date.
 * That rule is what stops the app from inventing a cycle day.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount(
            name = "Onboarding Test",
            email = "onboarding.test@example.com",
            password = "athaura2026",
            onboardingDone = false
        )
        TestSeed.login("onboarding.test@example.com", "athaura2026")
    }

    @Test
    fun onboardingBlocksFinishUntilADateIsPicked() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Continue").fetchSemanticsNodes().isNotEmpty()
        }
        // Step one asks for the last period: with nothing picked, the primary action stays disabled.
        rule.onNodeWithText("Continue").assertIsNotEnabled()
    }
}

/** Saving from the Log screen must persist and come back as an edit of the same day. */
@RunWith(AndroidJUnit4::class)
class SaveLogTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount("Log Test", "log.test@example.com", "athaura2026")
        TestSeed.login("log.test@example.com", "athaura2026")
    }

    @Test
    fun savingAMoodChangesTheButtonToUpdate() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Log").fetchSemanticsNodes().isNotEmpty()
        }
        // "Log" also appears as a link inside the week card; the nav item carries a description.
        rule.onNode(hasContentDescription("Log") and hasClickAction()).performClick()

        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Save log").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText("Calm")[0].performClick()
        rule.onNodeWithText("Save log").performClick()

        // Leave the screen and come back: the entry has to survive the round trip through storage.
        Thread.sleep(2_000)
        rule.onNode(hasContentDescription("Today") and hasClickAction()).performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Log period").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasContentDescription("Log") and hasClickAction()).performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Update log").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Update log").assertExists()
    }
}

/** Two accounts on one phone must not share entries or the name shown on Today. */
@RunWith(AndroidJUnit4::class)
class AccountSwitchTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount("First Person", "first@example.com", "athaura2026")
        TestSeed.createAccount("Second Person", "second@example.com", "athaura2026")
        TestSeed.login("first@example.com", "athaura2026")
    }

    @Test
    fun switchingChangesTheAccountInUse() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("First Person", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText("Settings") and hasClickAction()).performClick()

        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Switch").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText("Switch")[0].performClick()

        // The confirmation dialog repeats the word; the last match is its confirm button.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Switch account?").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText("Switch")[rule.onAllNodesWithText("Switch")
            .fetchSemanticsNodes().size - 1].performClick()

        // Back on Today, the greeting belongs to the other account.
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Second Person", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText("Today") and hasClickAction()).performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Second Person", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}

/**
 * The two flows that need the outside world. Kept as explicit placeholders so the gap is visible
 * in the test report instead of being silently absent.
 */
@RunWith(AndroidJUnit4::class)
class CloudFlowsTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    @org.junit.Ignore(
        "Needs a Google account on the device and the system account picker; verified manually " +
            "on 26 Nov 2026 (see docs/SECURITY_AND_SYNC_2026-11-23.md)."
    )
    fun googleSignIn() = Unit

    @Test
    @org.junit.Ignore(
        "Needs live Firestore credentials; the merge logic is covered by unit tests and the " +
            "hand-over was verified manually on 23 Nov 2026."
    )
    fun restoreFromCloud() = Unit
}
