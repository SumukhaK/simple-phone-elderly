package dev.sumukh.simplephone.ui.health

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HealthDetailsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsReasonsAndFixButtons() {
        val state =
            HomeUiState(
                state = ProtectionState.DEGRADED,
                statusCopy = ProtectionStateMapper.statusCopy(ProtectionState.DEGRADED),
                reasons = ProtectionStateMapper.mapReasons(listOf("exact alarms are not allowed; inexact fallback only")),
                loading = false,
            )
        composeRule.setContent {
            SimplePhoneTheme {
                HealthDetailsScreen(uiState = state, onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("What is wrong:").assertIsDisplayed()
        composeRule.onNodeWithText("1. Exact alarms are off; inexact fallback only.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Fix")[0].assertIsDisplayed()
    }
}
