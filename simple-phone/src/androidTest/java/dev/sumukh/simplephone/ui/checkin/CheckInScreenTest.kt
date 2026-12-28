package dev.sumukh.simplephone.ui.checkin

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.CheckInPolicy
import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.CheckInSource
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CheckInScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun result(observerReached: Boolean): ManualCheckInResult =
        ManualCheckInResult(
            record =
                CheckInRecord(
                    id = 1L,
                    at = 1_700_000_000_000L,
                    source = CheckInSource.MANUAL,
                    deliveredToObserver = observerReached,
                ),
            observerReached = observerReached,
            deliveryCopy = CheckInPolicy.deliveryStatus(observerReached),
        )

    @Test
    fun promptShowsCheckInButton() {
        composeRule.setContent {
            SimplePhoneTheme {
                CheckInScreen(uiState = CheckInUiState(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Tells your family you are okay.").assertIsDisplayed()
        composeRule.onNodeWithTag("check_in_button").assertIsDisplayed()
    }

    @Test
    fun checkInButtonMeets72dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                CheckInScreen(uiState = CheckInUiState(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("check_in_button").assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun checkInButtonSendsIntent() {
        val intents = mutableListOf<CheckInIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CheckInScreen(uiState = CheckInUiState(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithTag("check_in_button").performClick()
        assertEquals(CheckInIntent.CheckIn, intents.single())
    }

    @Test
    fun confirmationShowsTimeAndDeliveredCopy() {
        composeRule.setContent {
            SimplePhoneTheme {
                CheckInScreen(uiState = CheckInUiState(result = result(observerReached = true)), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("✓ Checked in").assertIsDisplayed()
        composeRule.onNodeWithText(CheckInPolicy.DELIVERED_COPY).assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun offlineConfirmationShowsSavedOnlyCopy() {
        composeRule.setContent {
            SimplePhoneTheme {
                CheckInScreen(uiState = CheckInUiState(result = result(observerReached = false)), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText(CheckInPolicy.SAVED_ONLY_COPY).assertIsDisplayed()
        composeRule.onNodeWithText(CheckInPolicy.DELIVERED_COPY).assertDoesNotExist()
    }

    @Test
    fun doneButtonSendsDoneIntent() {
        val intents = mutableListOf<CheckInIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CheckInScreen(
                    uiState = CheckInUiState(result = result(observerReached = true)),
                    onIntent = { intents.add(it) },
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Done").performClick()
        assertEquals(CheckInIntent.Done, intents.single())
    }
}
