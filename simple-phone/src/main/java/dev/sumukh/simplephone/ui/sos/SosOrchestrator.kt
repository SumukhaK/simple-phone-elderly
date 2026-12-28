package dev.sumukh.simplephone.ui.sos

import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.LocationGateway
import dev.sumukh.simplephone.core.SmsGateway
import kotlinx.coroutines.flow.first

/** Result of dispatching an SOS after the countdown. */
data class SosDispatchResult(
    val primaryContact: Contact?,
    val callSucceeded: Boolean,
    val callFallbackUsed: Boolean,
    val smsContacts: List<Contact>,
    val smsSucceeded: Boolean,
    val smsFallbackUsed: Boolean,
    val locationIncluded: Boolean,
    val locationUnavailable: Boolean,
)

/** Executes SOS side effects: call primary contact, SMS emergency contacts, optional location. */
class SosOrchestrator(
    private val contactRepository: ContactRepository,
    private val callGateway: CallGateway,
    private val smsGateway: SmsGateway,
    private val locationGateway: LocationGateway,
) {
    suspend fun dispatch(testMode: Boolean): SosDispatchResult {
        val contacts = contactRepository.contacts.first()
        val primary = contacts.firstOrNull { it.isEmergency } ?: contacts.firstOrNull()
        val emergencyContacts = contacts.filter { it.isEmergency }
        if (testMode) return simulatedResult(primary, emergencyContacts)
        val callResult = primary?.let { callGateway.call(it.phoneNumber) }
        val location = locationGateway.currentLocation()
        val message = buildMessage(location)
        val smsResults = emergencyContacts.map { contact -> smsGateway.send(contact.phoneNumber, message) }
        return SosDispatchResult(
            primaryContact = primary,
            callSucceeded = callResult?.succeeded == true,
            callFallbackUsed = callResult?.fallbackUsed == true,
            smsContacts = emergencyContacts,
            smsSucceeded = smsResults.isNotEmpty() && smsResults.all { it.succeeded },
            smsFallbackUsed = smsResults.any { it.fallbackUsed },
            locationIncluded = location != null,
            locationUnavailable = location == null,
        )
    }

    private fun simulatedResult(
        primary: Contact?,
        emergencyContacts: List<Contact>,
    ): SosDispatchResult =
        SosDispatchResult(
            primaryContact = primary,
            callSucceeded = true,
            callFallbackUsed = false,
            smsContacts = emergencyContacts,
            smsSucceeded = true,
            smsFallbackUsed = false,
            locationIncluded = false,
            locationUnavailable = true,
        )

    private fun buildMessage(location: String?): String =
        if (location != null) {
            "SOS from Simple Phone. I need help. Location: $location"
        } else {
            "SOS from Simple Phone. I need help. Location unavailable."
        }
}
