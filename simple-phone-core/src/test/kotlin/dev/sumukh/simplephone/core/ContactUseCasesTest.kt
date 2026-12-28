package dev.sumukh.simplephone.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactUseCasesTest {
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

        fun current(): List<Contact> = state.value
    }

    private fun contact(
        id: String,
        phone: String = "+919800000000",
        emergency: Boolean = false,
        name: String = "Contact $id",
    ): Contact = Contact(id = id, name = name, phoneNumber = phone, isEmergency = emergency)

    @Test
    fun addsContactWithinLimit() =
        runTest {
            val repository = FakeContactRepository()
            val useCases = ContactUseCases(repository)
            val result = useCases.add(contact("1", emergency = true))
            assertEquals(ContactResult.Success, result)
            assertEquals(1, repository.current().size)
        }

    @Test
    fun rejectsSixthFavourite() =
        runTest {
            val existing = listOf(contact("1", emergency = true)) + (2..5).map { contact(it.toString()) }
            val repository = FakeContactRepository(existing)
            val useCases = ContactUseCases(repository)
            val result = useCases.add(contact("6"))
            assertTrue(result is ContactResult.Invalid)
            assertTrue((result as ContactResult.Invalid).errors.any { it.contains("At most 5") })
            assertEquals(5, repository.current().size)
        }

    @Test
    fun rejectsSecondEmergencyContact() =
        runTest {
            val repository = FakeContactRepository(listOf(contact("1", emergency = true)))
            val useCases = ContactUseCases(repository)
            val result = useCases.add(contact("2", emergency = true))
            assertTrue(result is ContactResult.Invalid)
            assertTrue((result as ContactResult.Invalid).errors.any { it.contains("Only one emergency") })
        }

    @Test
    fun rejectsInvalidPhoneNumber() =
        runTest {
            val repository = FakeContactRepository()
            val useCases = ContactUseCases(repository)
            val result = useCases.add(contact("1", phone = "abc"))
            assertTrue(result is ContactResult.Invalid)
            assertTrue((result as ContactResult.Invalid).errors.any { it.contains("at least 3 digits") })
        }

    @Test
    fun rejectsBlankName() =
        runTest {
            val repository = FakeContactRepository()
            val useCases = ContactUseCases(repository)
            val result = useCases.add(contact("1", name = "   "))
            assertTrue(result is ContactResult.Invalid)
            assertTrue((result as ContactResult.Invalid).errors.any { it.contains("name") })
        }

    @Test
    fun removesNonEmergencyContact() =
        runTest {
            val repository = FakeContactRepository(listOf(contact("1", emergency = true), contact("2")))
            val useCases = ContactUseCases(repository)
            assertEquals(ContactResult.Success, useCases.remove("2"))
            assertEquals(listOf("1"), repository.current().map { it.id })
        }

    @Test
    fun rejectsRemovingOnlyEmergencyContact() =
        runTest {
            val repository = FakeContactRepository(listOf(contact("1", emergency = true), contact("2")))
            val useCases = ContactUseCases(repository)
            val result = useCases.remove("1")
            assertTrue(result is ContactResult.Invalid)
            assertTrue((result as ContactResult.Invalid).errors.any { it.contains("emergency") })
            assertEquals(2, repository.current().size)
        }

    @Test
    fun replaceAllValidatesList() =
        runTest {
            val repository = FakeContactRepository()
            val useCases = ContactUseCases(repository)
            val invalid = useCases.replaceAll(listOf(contact("1")))
            assertTrue(invalid is ContactResult.Invalid)
            assertEquals(ContactResult.Success, useCases.replaceAll(listOf(contact("1", emergency = true))))
            assertEquals(1, repository.current().size)
        }
}
