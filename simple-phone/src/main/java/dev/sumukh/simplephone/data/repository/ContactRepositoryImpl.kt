package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow

class ContactRepositoryImpl(
    private val store: LocalStore,
) : ContactRepository {
    override val contacts: Flow<List<Contact>> = store.contacts

    override suspend fun replaceAll(contacts: List<Contact>) {
        store.updateContacts { contacts }
    }

    override suspend fun add(contact: Contact) {
        store.updateContacts { current -> current.filterNot { it.id == contact.id } + contact }
    }

    override suspend fun remove(id: String) {
        store.updateContacts { current -> current.filterNot { it.id == id } }
    }
}
