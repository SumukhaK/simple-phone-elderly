package dev.sumukh.simplephone.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.SentMessage
import dev.sumukh.simplephone.core.SentMessageRepository
import dev.sumukh.simplephone.core.SmsGateway
import dev.sumukh.simplephone.core.SmsMode
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** One recent conversation derived from contacts and locally sent messages. */
data class ConversationSummary(
    val contact: Contact,
    val lastMessage: SentMessage,
)

/** Outcome of a send attempt, mapped to localized text by the UI. */
sealed interface SendOutcome {
    data object Sent : SendOutcome

    data object OpenedMessagingApp : SendOutcome

    data object MissingRecipient : SendOutcome

    data object EmptyMessage : SendOutcome

    data class Error(
        val message: String,
    ) : SendOutcome
}

/** State shared by the Messages and Compose message screens. */
data class MessagesUiState(
    val conversations: List<ConversationSummary> = emptyList(),
    val contacts: List<Contact> = emptyList(),
    val useComposeFallback: Boolean = false,
    val selectedContact: Contact? = null,
    val draft: String = "",
    val sendOutcome: SendOutcome? = null,
    val loading: Boolean = true,
)

/** User actions on the Messages and Compose message screens. */
sealed interface MessagesIntent {
    data class SelectRecipient(
        val contact: Contact,
    ) : MessagesIntent

    data class UpdateDraft(
        val text: String,
    ) : MessagesIntent

    data object Send : MessagesIntent

    data object ClearOutcome : MessagesIntent
}

/** Loads recent conversations and sends SMS through the gateway. */
class MessagesViewModel(
    private val contactRepository: ContactRepository,
    private val sentMessageRepository: SentMessageRepository,
    private val smsGateway: SmsGateway,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MessagesUiState())
    val uiState: StateFlow<MessagesUiState> = _uiState.asStateFlow()

    init {
        _uiState.value = _uiState.value.copy(useComposeFallback = smsGateway.smsMode() == SmsMode.COMPOSE)
        viewModelScope.launch {
            combine(contactRepository.contacts, sentMessageRepository.messages) { contacts, messages ->
                val sortedContacts = contacts.sortedWith(compareBy<Contact> { it.priority }.thenBy { it.name })
                val latestByContact = messages.groupBy { it.contactId }.mapValues { entry -> entry.value.maxBy { it.at } }
                val conversations =
                    sortedContacts
                        .mapNotNull { contact ->
                            latestByContact[contact.id]?.let { message -> ConversationSummary(contact, message) }
                        }.sortedByDescending { it.lastMessage.at }
                sortedContacts to conversations
            }.collect { (contacts, conversations) ->
                _uiState.value =
                    _uiState.value.copy(
                        contacts = contacts,
                        conversations = conversations,
                        loading = false,
                    )
            }
        }
    }

    fun onIntent(intent: MessagesIntent) {
        when (intent) {
            is MessagesIntent.SelectRecipient ->
                _uiState.value =
                    _uiState.value.copy(
                        selectedContact = intent.contact,
                        sendOutcome = null,
                    )
            is MessagesIntent.UpdateDraft -> _uiState.value = _uiState.value.copy(draft = intent.text)
            MessagesIntent.Send -> send()
            MessagesIntent.ClearOutcome -> _uiState.value = _uiState.value.copy(sendOutcome = null)
        }
    }

    private fun send() {
        val state = _uiState.value
        val recipient = state.selectedContact
        val body = state.draft.trim()
        val validation =
            when {
                recipient == null -> SendOutcome.MissingRecipient
                body.isEmpty() -> SendOutcome.EmptyMessage
                else -> null
            }
        if (validation != null || recipient == null) {
            _uiState.value = state.copy(sendOutcome = validation)
            return
        }
        viewModelScope.launch {
            val result = smsGateway.send(recipient.phoneNumber, body)
            if (result.succeeded) {
                val now = clock()
                sentMessageRepository.add(
                    SentMessage(
                        id = now,
                        at = now,
                        contactId = recipient.id,
                        contactName = recipient.name,
                        phoneNumber = recipient.phoneNumber,
                        body = body,
                        deliveredDirectly = !result.fallbackUsed,
                    ),
                )
                _uiState.value =
                    _uiState.value.copy(
                        draft = "",
                        sendOutcome = if (result.fallbackUsed) SendOutcome.OpenedMessagingApp else SendOutcome.Sent,
                    )
            } else {
                _uiState.value =
                    _uiState.value.copy(
                        sendOutcome = SendOutcome.Error(result.message.ifBlank { "Unable to send message" }),
                    )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    MessagesViewModel(
                        contactRepository = container.contactRepository,
                        sentMessageRepository = container.sentMessageRepository,
                        smsGateway = container.smsGateway,
                    )
                }
            }
    }
}
