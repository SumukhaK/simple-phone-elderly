package dev.sumukh.simplephone.ui.contacts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CallFamilyScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val meera = Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0)
    private val ravi = Contact(id = "2", name = "Ravi", phoneNumber = "+919800000002", priority = 1)

    private fun state(
        contacts: List<Contact> = listOf(meera, ravi),
        useDialerFallback: Boolean = false,
        pendingRemoval: Contact? = null,
        errorMessage: String? = null,
    ): ContactsUiState =
        ContactsUiState(
            contacts = contacts,
            useDialerFallback = useDialerFallback,
            pendingRemoval = pendingRemoval,
            errorMessage = errorMessage,
            loading = false,
        )

    @Test
    fun showsContactsAndCallButton() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Meera").assertIsDisplayed()
        composeRule.onNodeWithText("+919800000001").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Call Meera at +919800000001").assertIsDisplayed()
    }

    @Test
    fun showsOpenDialerLabelWhenFallback() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(useDialerFallback = true), onIntent = {}, onBack = {})
            }
        }
        composeRule.onAllNodesWithText("Open dialer")[0].assertIsDisplayed()
    }

    @Test
    fun contactCardAndCallButtonMeetTouchTargets() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("contact_card_1").assertHeightIsAtLeast(72.dp)
        composeRule.onNodeWithContentDescription("Call Meera at +919800000001").assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun tappingCallSendsCallIntent() {
        val intents = mutableListOf<ContactsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("Call Meera at +919800000001").performClick()
        assertEquals(ContactsIntent.Call(meera), intents.single())
    }

    @Test
    fun removeRequiresConfirmation() {
        val intents = mutableListOf<ContactsIntent>()
        var uiState by mutableStateOf(state())
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(
                    uiState = uiState,
                    onIntent = { intent ->
                        intents.add(intent)
                        if (intent is ContactsIntent.RequestRemove) {
                            uiState = uiState.copy(pendingRemoval = intent.contact)
                        }
                    },
                    onBack = {},
                    caregiverMode = true,
                )
            }
        }
        composeRule.onAllNodesWithText("Remove")[0].performClick()
        composeRule.onNodeWithText("Remove Meera?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(ContactsIntent.RequestRemove(meera), intents.first())
        assertEquals(ContactsIntent.CancelRemove, intents.last())
        assertEquals(2, intents.size)
    }

    @Test
    fun caregiverCanAddContact() {
        val intents = mutableListOf<ContactsIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(
                    uiState = state(),
                    onIntent = { intents.add(it) },
                    onBack = {},
                    caregiverMode = true,
                )
            }
        }
        composeRule.onNodeWithText("Add contact").performClick()
        composeRule.onNodeWithTag("contact_name_field").performTextInput("Dr. Rao")
        composeRule.onNodeWithTag("contact_phone_field").performTextInput("+918000000003")
        composeRule.onNodeWithTag("add_contact_confirm").performClick()
        val added = (intents.single() as ContactsIntent.Add).contact
        assertEquals("Dr. Rao", added.name)
        assertEquals("+918000000003", added.phoneNumber)
    }

    @Test
    fun parentModeHidesAddAndRemove() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Add contact").assertDoesNotExist()
        composeRule.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun showsErrorBanner() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(errorMessage = "Unable to open dialer"), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Unable to open dialer").assertIsDisplayed()
    }

    @Test
    fun emptyStateShowsHint() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(uiState = state(contacts = emptyList()), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("No contacts yet. Ask your caregiver to add contacts.").assertIsDisplayed()
    }
}
