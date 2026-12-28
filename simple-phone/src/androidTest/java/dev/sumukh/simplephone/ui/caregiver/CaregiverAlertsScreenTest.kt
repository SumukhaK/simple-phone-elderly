package dev.sumukh.simplephone.ui.caregiver

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CaregiverAlertsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state(
        testAlertStatus: TestAlertStatus? = null,
        saved: Boolean = false,
        errorMessage: String? = null,
    ): CaregiverAlertsUiState =
        CaregiverAlertsUiState(
            observerUrl = "https://observer.example.com",
            smsEnabled = true,
            caregiverPhoneNumber = "+919800000001",
            cooldownMinutes = "60",
            testAlertStatus = testAlertStatus,
            saved = saved,
            errorMessage = errorMessage,
            loading = false,
        )

    @Test
    fun showsObserverUrlSmsCooldownAndTestAlert() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverAlertsScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Observer URL").assertIsDisplayed()
        composeRule.onNodeWithText("Send caregiver alerts by SMS").assertIsDisplayed()
        composeRule.onNodeWithText("Caregiver phone number").assertIsDisplayed()
        composeRule.onNodeWithText("Alert cooldown (minutes)").assertIsDisplayed()
        composeRule.onNodeWithText("Test alert").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun testAlertButtonSendsIntent() {
        val intents = mutableListOf<CaregiverAlertsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverAlertsScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithText("Test alert").performScrollTo().performClick()
        assertEquals(CaregiverAlertsIntent.SendTestAlert, intents.single())
    }

    @Test
    fun saveButtonSendsIntent() {
        val intents = mutableListOf<CaregiverAlertsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverAlertsScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithText("Save").performScrollTo().performClick()
        assertEquals(CaregiverAlertsIntent.Save, intents.single())
    }

    @Test
    fun showsTestAlertSentMessage() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverAlertsScreen(uiState = state(testAlertStatus = TestAlertStatus.SENT), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Test alert sent").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun showsTestAlertFailureMessage() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverAlertsScreen(uiState = state(testAlertStatus = TestAlertStatus.FAILED), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Test alert could not be delivered").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun saveAndTestAlertButtonsMeet64dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverAlertsScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Save").assertHeightIsAtLeast(64.dp)
        composeRule.onNodeWithText("Test alert").assertHeightIsAtLeast(64.dp)
    }
}
