package dev.sumukh.simplephone.ui.messages

import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.PlatformActionResult
import dev.sumukh.simplephone.core.SentMessage
import dev.sumukh.simplephone.core.SentMessageRepository
import dev.sumukh.simplephone.core.SmsGateway
import dev.sumukh.simplephone.core.SmsMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeContactRepository(
        initial: List<Contact> = emptyList(),
    ) : ContactRepository {
        private val state = MutableStateFlow(initial)
        override val contacts: Flow<List<Contact>> = state

        override suspend fun replaceAll(contacts: List<Contact>) {
            state.value = contacts
        }

        override suspend fun add(contact: Contact) {
            state.value = state.value.filterNot { it.id == contact.id } + contact
        }

        override suspend fun remove(id: String) {
            state.value = state.value.filterNot { it.id == id }
        }
    }

    private class FakeSentMessageRepository(
        initial: List<SentMessage> = emptyList(),
    ) : SentMessageRepository {
        private val state = MutableStateFlow(initial)
        override val messages: Flow<List<SentMessage>> = state

        override suspend fun add(message: SentMessage) {
            state.value = state.value + message
        }

        fun current(): List<SentMessage> = state.value
    }

    private class FakeSmsGateway(
        var mode: SmsMode = SmsMode.DIRECT_SEND,
        var result: PlatformActionResult = PlatformActionResult(succeeded = true),
    ) : SmsGateway {
        val sent = mutableListOf<Pair<String, String>>()

        override fun send(
            phoneNumber: String,
            message: String,
        ): PlatformActionResult {
            sent.add(phoneNumber to message)
            return result
        }

        override fun smsMode(): SmsMode = mode
    }

    private val meera = Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0)
    private val ravi = Contact(id = "2", name = "Ravi", phoneNumber = "+919800000002", priority = 1)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun buildsConversationsFromLatestSentMessage() =
        runTest(dispatcher) {
            val messages =
                FakeSentMessageRepository(
                    listOf(
                        SentMessage(
                            id = 1,
                            at = 100,
                            contactId = "1",
                            contactName = "Meera",
                            phoneNumber = meera.phoneNumber,
                            body = "Old",
                            deliveredDirectly = true,
                        ),
                        SentMessage(
                            id = 2,
                            at = 200,
                            contactId = "1",
                            contactName = "Meera",
                            phoneNumber = meera.phoneNumber,
                            body = "New",
                            deliveredDirectly = true,
                        ),
                        SentMessage(
                            id = 3,
                            at = 150,
                            contactId = "2",
                            contactName = "Ravi",
                            phoneNumber = ravi.phoneNumber,
                            body = "Hi",
                            deliveredDirectly = true,
                        ),
                    ),
                )
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(ravi, meera)),
                    sentMessageRepository = messages,
                    smsGateway = FakeSmsGateway(),
                )
            advanceUntilIdle()
            val conversations = viewModel.uiState.value.conversations
            assertEquals(listOf("1", "2"), conversations.map { it.contact.id })
            assertEquals("New", conversations.first().lastMessage.body)
        }

    @Test
    fun sendWithDirectSmsStoresMessageAndReportsSent() =
        runTest(dispatcher) {
            val messages = FakeSentMessageRepository()
            val gateway = FakeSmsGateway()
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    sentMessageRepository = messages,
                    smsGateway = gateway,
                    clock = { 500L },
                )
            advanceUntilIdle()
            viewModel.onIntent(MessagesIntent.SelectRecipient(meera))
            viewModel.onIntent(MessagesIntent.UpdateDraft("Are you okay?"))
            viewModel.onIntent(MessagesIntent.Send)
            advanceUntilIdle()
            assertEquals(listOf(meera.phoneNumber to "Are you okay?"), gateway.sent)
            assertEquals(SendOutcome.Sent, viewModel.uiState.value.sendOutcome)
            assertEquals("", viewModel.uiState.value.draft)
            assertEquals(1, messages.current().size)
            assertTrue(messages.current().single().deliveredDirectly)
        }

    @Test
    fun sendWithFallbackReportsOpenedMessagingApp() =
        runTest(dispatcher) {
            val messages = FakeSentMessageRepository()
            val gateway = FakeSmsGateway(result = PlatformActionResult(succeeded = true, fallbackUsed = true))
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    sentMessageRepository = messages,
                    smsGateway = gateway,
                )
            advanceUntilIdle()
            viewModel.onIntent(MessagesIntent.SelectRecipient(meera))
            viewModel.onIntent(MessagesIntent.UpdateDraft("Hello"))
            viewModel.onIntent(MessagesIntent.Send)
            advanceUntilIdle()
            assertEquals(SendOutcome.OpenedMessagingApp, viewModel.uiState.value.sendOutcome)
            assertEquals(false, messages.current().single().deliveredDirectly)
        }

    @Test
    fun sendFailureReportsError() =
        runTest(dispatcher) {
            val gateway = FakeSmsGateway(result = PlatformActionResult(succeeded = false, message = "SMS permission is missing"))
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    sentMessageRepository = FakeSentMessageRepository(),
                    smsGateway = gateway,
                )
            advanceUntilIdle()
            viewModel.onIntent(MessagesIntent.SelectRecipient(meera))
            viewModel.onIntent(MessagesIntent.UpdateDraft("Hello"))
            viewModel.onIntent(MessagesIntent.Send)
            advanceUntilIdle()
            assertEquals(SendOutcome.Error("SMS permission is missing"), viewModel.uiState.value.sendOutcome)
        }

    @Test
    fun sendWithoutRecipientReportsMissingRecipient() =
        runTest(dispatcher) {
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    sentMessageRepository = FakeSentMessageRepository(),
                    smsGateway = FakeSmsGateway(),
                )
            advanceUntilIdle()
            viewModel.onIntent(MessagesIntent.UpdateDraft("Hello"))
            viewModel.onIntent(MessagesIntent.Send)
            assertEquals(SendOutcome.MissingRecipient, viewModel.uiState.value.sendOutcome)
        }

    @Test
    fun sendWithEmptyDraftReportsEmptyMessage() =
        runTest(dispatcher) {
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    sentMessageRepository = FakeSentMessageRepository(),
                    smsGateway = FakeSmsGateway(),
                )
            advanceUntilIdle()
            viewModel.onIntent(MessagesIntent.SelectRecipient(meera))
            viewModel.onIntent(MessagesIntent.Send)
            assertEquals(SendOutcome.EmptyMessage, viewModel.uiState.value.sendOutcome)
        }

    @Test
    fun composeFallbackWhenPermissionMissing() =
        runTest(dispatcher) {
            val viewModel =
                MessagesViewModel(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    sentMessageRepository = FakeSentMessageRepository(),
                    smsGateway = FakeSmsGateway(mode = SmsMode.COMPOSE),
                )
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.useComposeFallback)
            assertNull(viewModel.uiState.value.sendOutcome)
        }
}
