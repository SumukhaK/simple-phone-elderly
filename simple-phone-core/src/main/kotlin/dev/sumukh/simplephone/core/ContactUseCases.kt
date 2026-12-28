package dev.sumukh.simplephone.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Result of a contact mutation. */
sealed interface ContactResult {
    data object Success : ContactResult

    data class Invalid(
        val errors: List<String>,
    ) : ContactResult
}

/** Contact rules: list, add, remove, max 5 favourites and 1 emergency contact. */
class ContactUseCases(
    private val repository: ContactRepository,
) {
    val contacts: Flow<List<Contact>> = repository.contacts

    suspend fun add(contact: Contact): ContactResult {
        val current = repository.contacts.first()
        val others = current.filterNot { it.id == contact.id }
        val errors =
            buildList {
                if (others.size >= SetupValidator.MAX_FAVOURITES) {
                    add("At most ${SetupValidator.MAX_FAVOURITES} favourite contacts are allowed")
                }
                if (contact.isEmergency && others.any { it.isEmergency }) {
                    add("Only one emergency contact is allowed")
                }
                addAll(SetupValidator.validateContact(contact).errors)
            }
        if (errors.isNotEmpty()) return ContactResult.Invalid(errors)
        repository.add(contact)
        return ContactResult.Success
    }

    suspend fun remove(id: String): ContactResult {
        val current = repository.contacts.first()
        val target = current.firstOrNull { it.id == id }
        val errors =
            when {
                target == null -> listOf("Contact not found")
                target.isEmergency && current.count { it.isEmergency } <= 1 ->
                    listOf("At least one emergency contact is required")
                else -> emptyList()
            }
        if (errors.isNotEmpty()) return ContactResult.Invalid(errors)
        repository.remove(id)
        return ContactResult.Success
    }

    suspend fun replaceAll(contacts: List<Contact>): ContactResult {
        val validation = SetupValidator.validateContacts(contacts)
        if (!validation.isValid) return ContactResult.Invalid(validation.errors)
        repository.replaceAll(contacts)
        return ContactResult.Success
    }
}
