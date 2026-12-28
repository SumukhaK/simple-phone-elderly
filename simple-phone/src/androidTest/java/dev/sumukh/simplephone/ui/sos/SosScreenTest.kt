package dev.sumukh.simplephone.ui.sos

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.SosState
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SosScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val meera = Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0)

    private fun state(
        state: SosState = SosState.Idle,
        resumed: Boolean = false,
        result: SosDispatchResult? = null,
    ): SosUiState =
        SosUiState(
            state = state,
            primaryContact = meera,
            emergencyContacts = listOf(meera),
            resumedFromProcessDeath = resumed,
            dispatchResult = result,
        )

    @Test
    fun idleShowsStartAndTestButtons() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onAllNodesWithText("SOS")[0].assertIsDisplayed()
        composeRule.onAllNodesWithText("SOS")[1].assertIsDisplayed()
        composeRule.onNodeWithText("Test SOS").assertIsDisplayed()
    }

    @Test
    fun countdownShowsNumberExplanationAndCancel() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Countdown(5)), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("5").assertIsDisplayed()
        composeRule.onNodeWithText("Calling Meera in 5 s and sending an SMS to Meera").assertIsDisplayed()
        composeRule.onNodeWithText("CANCEL").assertIsDisplayed()
    }

    @Test
    fun countdownCancelButtonMeets72dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Countdown(5)), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("CANCEL").assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun countdownCancelSendsCancelIntent() {
        val intents = mutableListOf<SosIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Countdown(5)), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithText("CANCEL").performClick()
        assertEquals(SosIntent.Cancel, intents.single())
    }

    @Test
    fun testModeShowsTestOnlyBanner() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Countdown(5, testMode = true)), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Test only").assertIsDisplayed()
    }

    @Test
    fun resumedSessionShowsRetryAndCancel() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Countdown(3), resumed = true), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("SOS was started").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun completedShowsResultSummary() {
        val result =
            SosDispatchResult(
                primaryContact = meera,
                callSucceeded = true,
                callFallbackUsed = false,
                smsContacts = listOf(meera),
                smsSucceeded = true,
                smsFallbackUsed = false,
                locationIncluded = false,
                locationUnavailable = true,
            )
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(
                    uiState = state(SosState.Completed(callAttempted = true, smsAttempted = true), result = result),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("SOS sent").assertIsDisplayed()
        composeRule.onNodeWithText("✓ Calling Meera").assertIsDisplayed()
        composeRule.onNodeWithText("✓ SMS sent to Meera").assertIsDisplayed()
        composeRule.onNodeWithText("! Location not available").assertIsDisplayed()
    }

    @Test
    fun completedTestModeShowsTestOnlyBanner() {
        val result =
            SosDispatchResult(
                primaryContact = meera,
                callSucceeded = true,
                callFallbackUsed = false,
                smsContacts = listOf(meera),
                smsSucceeded = true,
                smsFallbackUsed = false,
                locationIncluded = false,
                locationUnavailable = true,
            )
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(
                    uiState =
                        state(
                            SosState.Completed(callAttempted = true, smsAttempted = true, testMode = true),
                            result = result,
                        ),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Test SOS complete").assertIsDisplayed()
        composeRule.onNodeWithText("Test only").assertIsDisplayed()
    }

    @Test
    fun cancelledShowsCancelledMessage() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Cancelled), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Cancelled").assertIsDisplayed()
        composeRule.onNodeWithText("No call or message was sent.").assertIsDisplayed()
    }

    @Test
    fun countdownSupports200PercentFontScale() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    SosScreen(uiState = state(SosState.Countdown(5)), onIntent = {}, onBack = {})
                }
            }
        }
        composeRule.onNodeWithText("5").assertExists()
        composeRule.onNodeWithText("CANCEL").assertExists()
    }

    @Test
    fun countdownHasPoliteLiveRegion() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(uiState = state(SosState.Countdown(5)), onIntent = {}, onBack = {})
            }
        }
        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assertExists()
    }
}
