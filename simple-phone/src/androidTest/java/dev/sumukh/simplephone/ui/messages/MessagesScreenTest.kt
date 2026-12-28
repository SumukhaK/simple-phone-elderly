package dev.sumukh.simplephone.ui.messages

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.SentMessage
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MessagesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val meera = Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0)
    private val ravi = Contact(id = "2", name = "Ravi", phoneNumber = "+919800000002", priority = 1)
    private val sent =
        SentMessage(
            id = 1,
            at = 1_700_000_000_000L,
            contactId = "1",
            contactName = "Meera",
            phoneNumber = meera.phoneNumber,
            body = "Are you okay? Call me.",
            deliveredDirectly = true,
        )

    private fun state(
        conversations: List<ConversationSummary> = listOf(ConversationSummary(meera, sent)),
        contacts: List<Contact> = listOf(meera, ravi),
        useComposeFallback: Boolean = false,
        selectedContact: Contact? = null,
        draft: String = "",
        sendOutcome: SendOutcome? = null,
    ): MessagesUiState =
        MessagesUiState(
            conversations = conversations,
            contacts = contacts,
            useComposeFallback = useComposeFallback,
            selectedContact = selectedContact,
            draft = draft,
            sendOutcome = sendOutcome,
            loading = false,
        )

    @Test
    fun messagesScreenShowsConversationsAndNewMessage() {
        composeRule.setContent {
            SimplePhoneTheme {
                MessagesScreen(uiState = state(), onBack = {}, onNewMessage = {}, onOpenConversation = {})
            }
        }
        composeRule.onNodeWithText("Meera").assertIsDisplayed()
        composeRule.onNodeWithText("Are you okay? Call me.").assertIsDisplayed()
        composeRule.onNodeWithText("New message").assertIsDisplayed()
    }

    @Test
    fun messagesScreenShowsFallbackNote() {
        composeRule.setContent {
            SimplePhoneTheme {
                MessagesScreen(
                    uiState = state(useComposeFallback = true),
                    onBack = {},
                    onNewMessage = {},
                    onOpenConversation = {},
                )
            }
        }
        composeRule.onNodeWithText("Your phone will open the messaging app to send.").assertIsDisplayed()
    }

    @Test
    fun messagesScreenEmptyState() {
        composeRule.setContent {
            SimplePhoneTheme {
                MessagesScreen(
                    uiState = state(conversations = emptyList()),
                    onBack = {},
                    onNewMessage = {},
                    onOpenConversation = {},
                )
            }
        }
        composeRule.onNodeWithText("No messages yet. Tap New message to send one.").assertIsDisplayed()
    }

    @Test
    fun tappingConversationOpensCompose() {
        var opened: Contact? = null
        composeRule.setContent {
            SimplePhoneTheme {
                MessagesScreen(
                    uiState = state(),
                    onBack = {},
                    onNewMessage = {},
                    onOpenConversation = { opened = it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Message Meera. Are you okay? Call me.").performClick()
        assertEquals(meera, opened)
    }

    @Test
    fun composeScreenShowsRecipientsAndSendButton() {
        composeRule.setContent {
            SimplePhoneTheme {
                ComposeMessageScreen(uiState = state(), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("Send to Meera").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Send to Ravi").assertIsDisplayed()
        composeRule.onNodeWithText("Send").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun composeScreenShowsOpenMessagingAppWhenFallback() {
        composeRule.setContent {
            SimplePhoneTheme {
                ComposeMessageScreen(uiState = state(useComposeFallback = true), onIntent = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Open messaging app").assertIsDisplayed()
        composeRule.onNodeWithText("Your phone will open the messaging app to send.").assertIsDisplayed()
    }

    @Test
    fun composeScreenSendsIntentOnSend() {
        val intents = mutableListOf<MessagesIntent>()
        composeRule.setContent {
            SimplePhoneTheme {
                ComposeMessageScreen(uiState = state(), onIntent = { intents.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithContentDescription("Send to Meera").performClick()
        composeRule.onNodeWithTag("message_draft_field").performTextInput("Hello")
        composeRule.onNodeWithText("Send").performClick()
        assertEquals(MessagesIntent.SelectRecipient(meera), intents[0])
        assertEquals(MessagesIntent.UpdateDraft("Hello"), intents[1])
        assertEquals(MessagesIntent.Send, intents[2])
    }

    @Test
    fun composeScreenShowsOutcomeBanner() {
        composeRule.setContent {
            SimplePhoneTheme {
                ComposeMessageScreen(
                    uiState = state(sendOutcome = SendOutcome.OpenedMessagingApp),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Opened your messaging app").assertIsDisplayed()
    }

    @Test
    fun composeScreenSupportsLargeText() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                SimplePhoneTheme {
                    ComposeMessageScreen(uiState = state(), onIntent = {}, onBack = {})
                }
            }
        }
        composeRule.onNodeWithContentDescription("Send to Meera").assertExists()
        composeRule.onNodeWithTag("message_draft_field").assertExists()
        composeRule.onNodeWithText("Send").assertHeightIsAtLeast(72.dp)
    }
}
