package dev.sumukh.simplephone.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.ui.navigation.Screen
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun stateFor(
        state: ProtectionState,
        reasons: List<String> = emptyList(),
    ): HomeUiState =
        HomeUiState(
            state = state,
            statusCopy = ProtectionStateMapper.statusCopy(state),
            reasons = ProtectionStateMapper.mapReasons(reasons),
            lastCheckInAt = 1_700_000_000_000L,
            loading = false,
        )

    @Test
    fun showsAllFourStatusStates() {
        var state by mutableStateOf(ProtectionState.PROTECTED)
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(uiState = stateFor(state), onIntent = {}, onNavigate = {})
            }
        }
        for (candidate in ProtectionState.entries) {
            state = candidate
            composeRule.onNodeWithText(ProtectionStateMapper.statusCopy(candidate).parentLabel).assertIsDisplayed()
        }
    }

    @Test
    fun showsSixActionsAndCaregiver() {
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(uiState = stateFor(ProtectionState.PROTECTED), onIntent = {}, onNavigate = {})
            }
        }
        composeRule.onNodeWithText("Call Family").assertIsDisplayed()
        composeRule.onNodeWithText("Messages").assertIsDisplayed()
        composeRule.onNodeWithText("Emergency").assertIsDisplayed()
        composeRule.onNodeWithText("SOS").assertIsDisplayed()
        composeRule.onNodeWithText("I'm OK").assertIsDisplayed()
        composeRule.onNodeWithText("Apps").assertIsDisplayed()
        composeRule.onNodeWithText("Caregiver").assertIsDisplayed()
    }

    @Test
    fun primaryActionsAreAtLeast72dpTall() {
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(uiState = stateFor(ProtectionState.PROTECTED), onIntent = {}, onNavigate = {})
            }
        }
        composeRule
            .onNodeWithContentDescription("Call Family. Opens your favourite contacts.")
            .assertHeightIsAtLeast(72.dp)
        composeRule
            .onNodeWithContentDescription("SOS. Starts a 5-second countdown to call for help.")
            .assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun actionsRemainAvailableAt200PercentFontScale() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    HomeScreen(uiState = stateFor(ProtectionState.PROTECTED), onIntent = {}, onNavigate = {})
                }
            }
        }
        composeRule.onNodeWithContentDescription("Call Family. Opens your favourite contacts.").assertExists()
        composeRule.onNodeWithContentDescription("Apps. Opens your allowed apps.").assertExists()
    }

    @Test
    fun statusCardHasCombinedDescription() {
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(
                    uiState = stateFor(ProtectionState.DEGRADED, listOf("device is in Doze")),
                    onIntent = {},
                    onNavigate = {},
                )
            }
        }
        composeRule
            .onNodeWithContentDescription(
                "Needs attention. Some protection is off. Ask your family to help.",
                substring = true,
            ).assertExists()
    }

    @Test
    fun tappingActionNavigates() {
        var navigated: Screen? = null
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(
                    uiState = stateFor(ProtectionState.PROTECTED),
                    onIntent = {},
                    onNavigate = { navigated = it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Call Family. Opens your favourite contacts.").performClick()
        assertEquals(Screen.CallFamily, navigated)
    }

    @Test
    fun statusCardIsPoliteLiveRegion() {
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(uiState = stateFor(ProtectionState.PROTECTED), onIntent = {}, onNavigate = {})
            }
        }
        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assertExists()
    }
}
