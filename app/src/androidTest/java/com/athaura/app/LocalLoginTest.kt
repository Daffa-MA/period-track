package com.athaura.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Local sign-in against a seeded account. Covers the two outcomes that matter: a wrong password
 * must say so and stay put, a right one must reach the signed-in app.
 */
@RunWith(AndroidJUnit4::class)
class LocalLoginTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seed() {
        TestSeed.wipe()
        TestSeed.createAccount("Kazu Test", "kazu.test@example.com", "athaura2026")
    }

    /** Email and password are the only editable fields on the Log in screen, in that order. */
    private fun typeCredentials(email: String, password: String) {
        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput(email)
        fields[1].performTextInput(password)
    }

    private fun openLoginScreen() {
        val alreadyThere = rule.onAllNodesWithText("ACCOUNTS ON THIS PHONE")
            .fetchSemanticsNodes().isNotEmpty()
        if (!alreadyThere) {
            // Welcome screen: its primary button reads "Log in" once an account exists.
            rule.onNode(hasText("Log in") and hasClickAction()).performClick()
        }
    }

    @Test
    fun wrongPasswordShowsErrorAndStays() {
        openLoginScreen()
        typeCredentials("kazu.test@example.com", "wrong-password")
        rule.onNode(hasText("Log in") and hasClickAction()).performClick()

        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Email or password is incorrect.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Email or password is incorrect.").assertExists()
    }

    @Test
    fun correctPasswordReachesHome() {
        openLoginScreen()
        typeCredentials("kazu.test@example.com", "athaura2026")
        rule.onNode(hasText("Log in") and hasClickAction()).performClick()

        // "Log period" only exists on the signed-in Today screen.
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Log period").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Log period").assertExists()
        // The greeting name comes from disk, so it proves this account loaded rather than any home.
        rule.onNodeWithText("Kazu Test", substring = true).assertExists()
    }
}
