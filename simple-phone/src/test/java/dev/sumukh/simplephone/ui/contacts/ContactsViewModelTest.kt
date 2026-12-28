package dev.sumukh.simplephone.ui.contacts

import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.ContactUseCases
import dev.sumukh.simplephone.core.PlatformActionResult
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactsViewModelTest {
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

    private class FakeCallGateway(
        var mode: CallMode = CallMode.DIRECT_CALL,
        var result: PlatformActionResult = PlatformActionResult(succeeded = true),
    ) : CallGateway {
        val calledNumbers = mutableListOf<String>()

        override fun call(phoneNumber: String): PlatformActionResult {
            calledNumbers.add(phoneNumber)
            return result
        }

        override fun callMode(): CallMode = mode
    }

    private fun contact(
        id: String,
        priority: Int = 0,
        emergency: Boolean = false,
    ): Contact = Contact(id = id, name = "Contact $id", phoneNumber = "+91980000000$id", isEmergency = emergency, priority = priority)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsContactsSortedByPriority() =
        runTest(dispatcher) {
            val repository = FakeContactRepository(listOf(contact("2", priority = 2), contact("1", priority = 1)))
            val viewModel = ContactsViewModel(ContactUseCases(repository), FakeCallGateway())
            advanceUntilIdle()
            assertEquals(
                listOf("1", "2"),
                viewModel.uiState.value.contacts
                    .map { it.id },
            )
            assertFalse(viewModel.uiState.value.loading)
        }

    @Test
    fun callInvokesGateway() =
        runTest(dispatcher) {
            val gateway = FakeCallGateway()
            val viewModel = ContactsViewModel(ContactUseCases(FakeContactRepository()), gateway)
            advanceUntilIdle()
            viewModel.onIntent(ContactsIntent.Call(contact("1")))
            assertEquals(listOf("+919800000001"), gateway.calledNumbers)
            assertNull(viewModel.uiState.value.errorMessage)
        }

    @Test
    fun callFailureShowsError() =
        runTest(dispatcher) {
            val gateway = FakeCallGateway(result = PlatformActionResult(succeeded = false, message = "No dialer"))
            val viewModel = ContactsViewModel(ContactUseCases(FakeContactRepository()), gateway)
            advanceUntilIdle()
            viewModel.onIntent(ContactsIntent.Call(contact("1")))
            assertEquals("No dialer", viewModel.uiState.value.errorMessage)
        }

    @Test
    fun dialerFallbackWhenPermissionMissing() =
        runTest(dispatcher) {
            val viewModel = ContactsViewModel(ContactUseCases(FakeContactRepository()), FakeCallGateway(mode = CallMode.DIALER))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.useDialerFallback)
        }

    @Test
    fun removeRequiresConfirmation() =
        runTest(dispatcher) {
            val repository = FakeContactRepository(listOf(contact("1", emergency = true), contact("2")))
            val viewModel = ContactsViewModel(ContactUseCases(repository), FakeCallGateway())
            advanceUntilIdle()
            viewModel.onIntent(ContactsIntent.RequestRemove(contact("2")))
            assertEquals(
                "2",
                viewModel.uiState.value.pendingRemoval
                    ?.id,
            )
            viewModel.onIntent(ContactsIntent.CancelRemove)
            assertNull(viewModel.uiState.value.pendingRemoval)
            assertEquals(2, viewModel.uiState.value.contacts.size)

            viewModel.onIntent(ContactsIntent.RequestRemove(contact("2")))
            viewModel.onIntent(ContactsIntent.ConfirmRemove)
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.pendingRemoval)
            assertEquals(
                listOf("1"),
                viewModel.uiState.value.contacts
                    .map { it.id },
            )
        }

    @Test
    fun addInvalidContactShowsError() =
        runTest(dispatcher) {
            val viewModel = ContactsViewModel(ContactUseCases(FakeContactRepository()), FakeCallGateway())
            advanceUntilIdle()
            viewModel.onIntent(ContactsIntent.Add(contact("1", emergency = true).copy(phoneNumber = "abc")))
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.errorMessage
                    ?.contains("at least 3 digits") == true,
            )
        }
}
