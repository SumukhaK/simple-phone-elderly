package dev.sumukh.simplephone.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactResult
import dev.sumukh.simplephone.core.ContactUseCases
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State for the Call Family screen. */
data class ContactsUiState(
    val contacts: List<Contact> = emptyList(),
    val useDialerFallback: Boolean = false,
    val pendingRemoval: Contact? = null,
    val errorMessage: String? = null,
    val loading: Boolean = true,
)

/** User actions on the Call Family screen. */
sealed interface ContactsIntent {
    data class Call(
        val contact: Contact,
    ) : ContactsIntent

    data class RequestRemove(
        val contact: Contact,
    ) : ContactsIntent

    data object ConfirmRemove : ContactsIntent

    data object CancelRemove : ContactsIntent

    data class Add(
        val contact: Contact,
    ) : ContactsIntent

    data object DismissError : ContactsIntent
}

/** Loads favourite contacts and handles calling, adding and removing. */
class ContactsViewModel(
    private val useCases: ContactUseCases,
    private val callGateway: CallGateway,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    init {
        _uiState.value = _uiState.value.copy(useDialerFallback = callGateway.callMode() == CallMode.DIALER)
        viewModelScope.launch {
            useCases.contacts.collect { contacts ->
                _uiState.value =
                    _uiState.value.copy(
                        contacts = contacts.sortedWith(compareBy<Contact> { it.priority }.thenBy { it.name }),
                        loading = false,
                    )
            }
        }
    }

    fun onIntent(intent: ContactsIntent) {
        when (intent) {
            is ContactsIntent.Call -> call(intent.contact)
            is ContactsIntent.RequestRemove -> _uiState.value = _uiState.value.copy(pendingRemoval = intent.contact)
            ContactsIntent.ConfirmRemove -> confirmRemove()
            ContactsIntent.CancelRemove -> _uiState.value = _uiState.value.copy(pendingRemoval = null)
            is ContactsIntent.Add -> add(intent.contact)
            ContactsIntent.DismissError -> _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }

    private fun call(contact: Contact) {
        val result = callGateway.call(contact.phoneNumber)
        if (!result.succeeded) {
            _uiState.value = _uiState.value.copy(errorMessage = result.message.ifBlank { "Unable to open dialer" })
        }
    }

    private fun confirmRemove() {
        val target = _uiState.value.pendingRemoval ?: return
        viewModelScope.launch {
            val result = useCases.remove(target.id)
            _uiState.value =
                _uiState.value.copy(
                    pendingRemoval = null,
                    errorMessage = (result as? ContactResult.Invalid)?.errors?.joinToString("\n"),
                )
        }
    }

    private fun add(contact: Contact) {
        viewModelScope.launch {
            val result = useCases.add(contact)
            _uiState.value =
                _uiState.value.copy(
                    errorMessage = (result as? ContactResult.Invalid)?.errors?.joinToString("\n"),
                )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    ContactsViewModel(
                        useCases = container.contactUseCases,
                        callGateway = container.callGateway,
                    )
                }
            }
    }
}
