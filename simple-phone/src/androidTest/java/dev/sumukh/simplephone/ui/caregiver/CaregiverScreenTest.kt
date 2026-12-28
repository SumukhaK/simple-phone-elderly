package dev.sumukh.simplephone.ui.caregiver

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CaregiverScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun health(): HomeUiState =
        HomeUiState(
            state = ProtectionState.DEGRADED,
            statusCopy = ProtectionStateMapper.statusCopy(ProtectionState.DEGRADED),
            reasons = ProtectionStateMapper.mapReasons(listOf("exact alarms are not allowed; inexact fallback only")),
            lastCheckInAt = 1_700_000_000_000L,
            nextExpectedAt = 1_700_003_600_000L,
            foregroundServiceRunning = true,
            loading = false,
        )

    private fun state(
        locked: Boolean = true,
        pinEntry: String = "",
        lockoutRemainingSeconds: Int = 0,
        errorMessage: String? = null,
        showStopConfirmation: Boolean = false,
    ): CaregiverUiState =
        CaregiverUiState(
            locked = locked,
            pinEntry = pinEntry,
            lockoutRemainingSeconds = lockoutRemainingSeconds,
            errorMessage = errorMessage,
            health = health(),
            permissions =
                listOf(
                    PermissionCheckItem(AppPermission.NOTIFICATIONS, granted = true),
                    PermissionCheckItem(AppPermission.EXACT_ALARM, granted = false),
                ),
            showStopConfirmation = showStopConfirmation,
        )

    @Test
    fun pinScreenShowsKeypadAndDots() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverPinScreen(uiState = state(pinEntry = "12"), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Enter your caregiver PIN").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("2 digits entered").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("OK").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Backspace").assertIsDisplayed()
    }

    @Test
    fun pinKeypadKeysMeet72dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverPinScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("1").assertHeightIsAtLeast(72.dp)
        composeRule.onNodeWithContentDescription("OK").assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun pinScreenShowsLockoutMessage() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverPinScreen(
                    uiState = state(lockoutRemainingSeconds = 30, errorMessage = "Too many attempts. Try again in 30 s."),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Too many attempts. Try again in 30 s.").assertIsDisplayed()
    }

    @Test
    fun pinDigitSendsIntent() {
        val intents = mutableListOf<CaregiverIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverPinScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("5").performClick()
        assertEquals(CaregiverIntent.Digit('5'), intents.single())
    }

    @Test
    fun caregiverHomeShowsHealthReasonsAndPermissions() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(uiState = state(locked = false), onIntent = {}, onNavigate = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("1. Exact alarms are off; inexact fallback only.").assertIsDisplayed()
        composeRule.onNodeWithText("Foreground service: running").assertIsDisplayed()
        composeRule.onNodeWithText("Permissions").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Notifications").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Exact alarms").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun caregiverHomePermissionFixSendsIntent() {
        val intents = mutableListOf<CaregiverIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(
                    uiState = state(locked = false),
                    onIntent = { intents.add(it) },
                    onNavigate = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("permission_action_EXACT_ALARM").performScrollTo().performClick()
        assertTrue(intents.contains(CaregiverIntent.FixPermission(AppPermission.EXACT_ALARM)))
    }

    @Test
    fun caregiverHomeStopCheckInRequiresConfirmation() {
        val intents = mutableListOf<CaregiverIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(
                    uiState = state(locked = false),
                    onIntent = { intents.add(it) },
                    onNavigate = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Stop check-in").performScrollTo().performClick()
        assertTrue(intents.contains(CaregiverIntent.RequestStopCheckIn))
    }

    @Test
    fun stopConfirmationDialogShowsTitleAndButtons() {
        val intents = mutableListOf<CaregiverIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(
                    uiState = state(locked = false, showStopConfirmation = true),
                    onIntent = { intents.add(it) },
                    onNavigate = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Stop hourly check-in?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(CaregiverIntent.CancelStopCheckIn, intents.single())
    }

    @Test
    fun caregiverHomeNavigatesToContacts() {
        var navigated: dev.sumukh.simplephone.ui.navigation.Screen? = null
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(
                    uiState = state(locked = false),
                    onIntent = {},
                    onNavigate = { navigated = it },
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("caregiver_nav_Contacts").performScrollTo().performClick()
        assertTrue(navigated == dev.sumukh.simplephone.ui.navigation.Screen.CaregiverContacts)
    }

    @Test
    fun caregiverHomeSupports200PercentFontScale() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    CaregiverHomeScreen(uiState = state(locked = false), onIntent = {}, onNavigate = {}, onBack = {})
                }
            }
        }
        composeRule.onNodeWithText("Permissions").assertExists()
        composeRule.onNodeWithTag("caregiver_nav_Contacts").assertExists()
        composeRule.onNodeWithText("Stop check-in").assertExists()
    }

    @Test
    fun caregiverHomeButtonsMeet64dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(uiState = state(locked = false), onIntent = {}, onNavigate = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("caregiver_nav_Contacts").assertHeightIsAtLeast(64.dp)
        composeRule.onNodeWithText("Stop check-in").assertHeightIsAtLeast(64.dp)
    }
}
