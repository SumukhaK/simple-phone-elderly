package dev.sumukh.simplephone.ui.apps

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val phone = AllowedApp(packageName = "com.example.phone", label = "Phone", order = 0)
    private val camera = AllowedApp(packageName = "com.example.camera", label = "Camera", order = 1)
    private val clock = AllowedApp(packageName = "com.example.clock", label = "Clock", order = 2)

    private fun state(
        allowedApps: List<AllowedApp> = listOf(phone, camera),
        launchableApps: List<AllowedApp> = listOf(phone, camera, clock),
        errorMessage: String? = null,
    ): AppsUiState =
        AppsUiState(
            allowedApps = allowedApps,
            launchableApps = launchableApps,
            errorMessage = errorMessage,
            loading = false,
        )

    @Test
    fun showsAllowedAppsGrid() {
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("Open Phone").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open Camera").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open Clock").assertDoesNotExist()
    }

    @Test
    fun appTileMeets96dpTarget() {
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("Open Phone").assertHeightIsAtLeast(96.dp)
    }

    @Test
    fun tappingAppSendsLaunchIntent() {
        val intents = mutableListOf<AppsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("Open Phone").performClick()
        assertEquals(AppsIntent.Launch(phone), intents.single())
    }

    @Test
    fun emptyStateShowsHint() {
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(uiState = state(allowedApps = emptyList()), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("No apps yet. Ask your caregiver to add apps.").assertIsDisplayed()
    }

    @Test
    fun caregiverModeShowsAddSectionAndRemove() {
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(uiState = state(), onIntent = {}, onBack = {}, caregiverMode = true)
            }
        }
        composeRule.onNodeWithText("Add apps").assertIsDisplayed()
        composeRule.onNodeWithText("Clock").assertIsDisplayed()
        composeRule.onAllNodesWithText("Remove")[0].assertIsDisplayed()
    }

    @Test
    fun caregiverModeRemoveRequiresConfirmation() {
        val intents = mutableListOf<AppsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(
                    uiState = state(),
                    onIntent = { intents.add(it) },
                    onBack = {},
                    caregiverMode = true,
                )
            }
        }
        composeRule.onAllNodesWithText("Remove")[0].performClick()
        composeRule.onNodeWithText("Remove Phone?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(0, intents.size)
    }

    @Test
    fun caregiverModeAddSendsAddIntent() {
        val intents = mutableListOf<AppsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                AppsScreen(
                    uiState = state(),
                    onIntent = { intents.add(it) },
                    onBack = {},
                    caregiverMode = true,
                )
            }
        }
        composeRule.onNodeWithText("Add").performClick()
        assertEquals(AppsIntent.Add(clock), intents.single())
    }

    @Test
    fun supports200PercentFontScale() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    AppsScreen(uiState = state(), onIntent = {}, onBack = {})
                }
            }
        }
        composeRule.onNodeWithContentDescription("Open Phone").assertExists()
        composeRule.onNodeWithContentDescription("Open Camera").assertExists()
    }
}
