package dev.sumukh.simplephone.ui.emergency

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmergencyScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state(
        emergencyNumber: String = "112",
        showConfirmation: Boolean = false,
        callOutcome: EmergencyCallOutcome? = null,
    ): EmergencyUiState =
        EmergencyUiState(
            emergencyNumber = emergencyNumber,
            showConfirmation = showConfirmation,
            callOutcome = callOutcome,
        )

    @Test
    fun showsEmergencyNumberAndCallButton() {
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Emergency number").assertIsDisplayed()
        composeRule.onNodeWithText("112").assertIsDisplayed()
        composeRule.onNodeWithText("Call 112").assertIsDisplayed()
    }

    @Test
    fun callButtonMeets72dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Call 112").assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun callButtonRequestsConfirmation() {
        val intents = mutableListOf<EmergencyIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithText("Call 112").performClick()
        assertEquals(EmergencyIntent.RequestCall, intents.single())
    }

    @Test
    fun confirmationModalShowsNumberAndCallButton() {
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(uiState = state(showConfirmation = true), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Call emergency number?").assertIsDisplayed()
        composeRule.onNodeWithText("This will call the emergency services. Number: 112").assertIsDisplayed()
        composeRule.onAllNodesWithText("Call 112")[1].assertIsDisplayed()
        composeRule.onNodeWithTag("emergency_cancel_dialog").assertIsDisplayed()
    }

    @Test
    fun confirmInModalSendsConfirmIntent() {
        val intents = mutableListOf<EmergencyIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(
                    uiState = state(showConfirmation = true),
                    onIntent = { intents.add(it) },
                    onBack = {},
                )
            }
        }
        composeRule.onAllNodesWithText("Call 112")[1].performClick()
        assertEquals(EmergencyIntent.ConfirmCall, intents.single())
    }

    @Test
    fun cancelInModalSendsCancelAndReturnsHome() {
        val intents = mutableListOf<EmergencyIntent>()
        var backed = false
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(
                    uiState = state(showConfirmation = true),
                    onIntent = { intents.add(it) },
                    onBack = { backed = true },
                )
            }
        }
        composeRule.onNodeWithTag("emergency_cancel_dialog").performClick()
        assertEquals(EmergencyIntent.Cancel, intents.single())
        assertTrue(backed)
    }

    @Test
    fun showsOutcomeBanner() {
        composeRule.setContent {
            SimplePhoneTheme {
                EmergencyScreen(
                    uiState = state(callOutcome = EmergencyCallOutcome.OpenedDialer),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Opened dialer for the emergency number").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
    }
}
