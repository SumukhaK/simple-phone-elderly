package dev.sumukh.simplephone.ui.sos

import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.LocationGateway
import dev.sumukh.simplephone.core.PlatformActionResult
import dev.sumukh.simplephone.core.SmsGateway
import dev.sumukh.simplephone.core.SmsMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SosOrchestratorTest {
    private class FakeContactRepository(
        initial: List<Contact>,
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
        var result: PlatformActionResult = PlatformActionResult(succeeded = true),
    ) : CallGateway {
        val calledNumbers = mutableListOf<String>()

        override fun call(phoneNumber: String): PlatformActionResult {
            calledNumbers.add(phoneNumber)
            return result
        }

        override fun callMode(): CallMode = CallMode.DIRECT_CALL
    }

    private class FakeSmsGateway(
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

        override fun smsMode(): SmsMode = SmsMode.DIRECT_SEND
    }

    private class FakeLocationGateway(
        var location: String? = "12.97,77.59",
    ) : LocationGateway {
        override suspend fun currentLocation(): String? = location
    }

    private val meera = Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0)
    private val ravi = Contact(id = "2", name = "Ravi", phoneNumber = "+919800000002", priority = 1)

    @Test
    fun callsPrimaryAndTextsEmergencyContactsWithLocation() =
        runTest {
            val callGateway = FakeCallGateway()
            val smsGateway = FakeSmsGateway()
            val orchestrator =
                SosOrchestrator(
                    contactRepository = FakeContactRepository(listOf(meera, ravi)),
                    callGateway = callGateway,
                    smsGateway = smsGateway,
                    locationGateway = FakeLocationGateway(),
                )
            val result = orchestrator.dispatch(testMode = false)
            assertEquals(listOf(meera.phoneNumber), callGateway.calledNumbers)
            assertEquals(listOf(meera.phoneNumber), smsGateway.sent.map { it.first })
            val message = smsGateway.sent.single().second
            assertTrue(message.contains("12.97,77.59"))
            assertTrue(result.callSucceeded)
            assertTrue(result.smsSucceeded)
            assertTrue(result.locationIncluded)
            assertFalse(result.locationUnavailable)
        }

    @Test
    fun omitsLocationWhenUnavailable() =
        runTest {
            val smsGateway = FakeSmsGateway()
            val orchestrator =
                SosOrchestrator(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    callGateway = FakeCallGateway(),
                    smsGateway = smsGateway,
                    locationGateway = FakeLocationGateway(location = null),
                )
            val result = orchestrator.dispatch(testMode = false)
            val message = smsGateway.sent.single().second
            assertTrue(message.contains("Location unavailable"))
            assertFalse(result.locationIncluded)
            assertTrue(result.locationUnavailable)
        }

    @Test
    fun testModeNeverCallsOrTexts() =
        runTest {
            val callGateway = FakeCallGateway()
            val smsGateway = FakeSmsGateway()
            val orchestrator =
                SosOrchestrator(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    callGateway = callGateway,
                    smsGateway = smsGateway,
                    locationGateway = FakeLocationGateway(),
                )
            val result = orchestrator.dispatch(testMode = true)
            assertTrue(callGateway.calledNumbers.isEmpty())
            assertTrue(smsGateway.sent.isEmpty())
            assertTrue(result.callSucceeded)
            assertTrue(result.smsSucceeded)
        }

    @Test
    fun reportsCallAndSmsFailures() =
        runTest {
            val orchestrator =
                SosOrchestrator(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    callGateway = FakeCallGateway(result = PlatformActionResult(succeeded = false)),
                    smsGateway = FakeSmsGateway(result = PlatformActionResult(succeeded = false)),
                    locationGateway = FakeLocationGateway(),
                )
            val result = orchestrator.dispatch(testMode = false)
            assertFalse(result.callSucceeded)
            assertFalse(result.smsSucceeded)
        }
}
