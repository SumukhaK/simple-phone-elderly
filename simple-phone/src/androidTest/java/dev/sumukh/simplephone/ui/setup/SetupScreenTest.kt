package dev.sumukh.simplephone.ui.setup

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.core.SetupStep
import dev.sumukh.simplephone.ui.caregiver.PermissionCheckItem
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state(
        step: SetupStep = SetupStep.WELCOME,
        health: HomeUiState = HomeUiState(),
        degradedAcknowledged: Boolean = false,
    ): SetupUiState =
        SetupUiState(
            step = step,
            health = health,
            degradedAcknowledged = degradedAcknowledged,
            loading = false,
        )

    @Test
    fun welcomeStepShowsTitleAndNext() {
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(uiState = state(), onIntent = {}, onDone = {})
            }
        }
        composeRule.onNodeWithText("Welcome to Simple Phone").assertIsDisplayed()
        composeRule.onNodeWithText("Next").assertIsDisplayed()
    }

    @Test
    fun nextSendsNextIntent() {
        val intents = mutableListOf<SetupIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(uiState = state(), onIntent = { intents.add(it) }, onDone = {})
            }
        }
        composeRule.onNodeWithText("Next").performClick()
        assertEquals(SetupIntent.Next, intents.single())
    }

    @Test
    fun languageStepShowsBothLanguages() {
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(uiState = state(step = SetupStep.LANGUAGE), onIntent = {}, onDone = {})
            }
        }
        composeRule.onNodeWithText("English").assertIsDisplayed()
        composeRule.onNodeWithText("ಕನ್ನಡ").assertIsDisplayed()
    }

    @Test
    fun contactsStepShowsAddForm() {
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(uiState = state(step = SetupStep.CONTACTS), onIntent = {}, onDone = {})
            }
        }
        composeRule.onNodeWithText("Add your family").assertIsDisplayed()
        composeRule.onNodeWithText("Add contact").assertIsDisplayed()
    }

    @Test
    fun verifyStepShowsDegradedAcknowledgement() {
        val health =
            HomeUiState(
                state = ProtectionState.DEGRADED,
                statusCopy = ProtectionStateMapper.statusCopy(ProtectionState.DEGRADED),
                reasons = ProtectionStateMapper.mapReasons(listOf("exact alarms are not allowed")),
                loading = false,
            )
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(uiState = state(step = SetupStep.VERIFY, health = health), onIntent = {}, onDone = {})
            }
        }
        composeRule.onNodeWithText("I understand protection is degraded").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Finish setup").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun doneStepShowsGoHome() {
        var done = false
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(
                    uiState = state(step = SetupStep.DONE),
                    onIntent = {},
                    onDone = { done = true },
                )
            }
        }
        composeRule.onNodeWithText("Setup complete").assertIsDisplayed()
        composeRule.onNodeWithText("Go to Home").performClick()
        assertEquals(true, done)
    }

    @Test
    fun supports200PercentFontScale() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    SetupScreen(uiState = state(), onIntent = {}, onDone = {})
                }
            }
        }
        composeRule.onNodeWithText("Welcome to Simple Phone").assertExists()
        composeRule.onNodeWithText("Next").assertExists()
    }

    @Test
    fun permissionsStepSupports200PercentFontScale() {
        val permissionsState =
            state(step = SetupStep.PERMISSIONS).copy(
                permissions = listOf(PermissionCheckItem(AppPermission.NOTIFICATIONS, granted = false)),
            )
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    SetupScreen(uiState = permissionsState, onIntent = {}, onDone = {})
                }
            }
        }
        composeRule.onNodeWithText("Allow Simple Phone to work").assertExists()
        composeRule.onNodeWithText("Allow").assertExists()
    }

    @Test
    fun nextButtonMeets72dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                SetupScreen(uiState = state(), onIntent = {}, onDone = {})
            }
        }
        composeRule.onNodeWithText("Next").assertHeightIsAtLeast(72.dp)
    }
}
