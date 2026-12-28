package dev.sumukh.simplephone.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PlatformFallbackPolicyTest {
    @Test
    fun callUsesDirectCallWhenPermissionGranted() {
        assertEquals(CallMode.DIRECT_CALL, PlatformFallbackPolicy.callMode(hasCallPermission = true))
    }

    @Test
    fun callFallsBackToDialerWithoutPermission() {
        assertEquals(CallMode.DIALER, PlatformFallbackPolicy.callMode(hasCallPermission = false))
    }

    @Test
    fun smsUsesDirectSendWhenPermissionGranted() {
        assertEquals(SmsMode.DIRECT_SEND, PlatformFallbackPolicy.smsMode(hasSmsPermission = true))
    }

    @Test
    fun smsFallsBackToComposeWithoutPermission() {
        assertEquals(SmsMode.COMPOSE, PlatformFallbackPolicy.smsMode(hasSmsPermission = false))
    }

    @Test
    fun callIntentUsesActionCallWhenPermitted() {
        val spec = PlatformIntentFactory.call("+919800000000", hasCallPermission = true)
        assertEquals(PlatformIntentFactory.ACTION_CALL, spec.action)
        assertEquals("tel:+919800000000", spec.dataUri)
    }

    @Test
    fun callIntentUsesActionDialWithoutPermission() {
        val spec = PlatformIntentFactory.call("+919800000000", hasCallPermission = false)
        assertEquals(PlatformIntentFactory.ACTION_DIAL, spec.action)
        assertEquals("tel:+919800000000", spec.dataUri)
    }

    @Test
    fun smsComposeIntentCarriesBodyAndRecipient() {
        val spec = PlatformIntentFactory.smsCompose("+919800000000", "I need help")
        assertEquals(PlatformIntentFactory.ACTION_SENDTO, spec.action)
        assertEquals("smsto:+919800000000", spec.dataUri)
        assertEquals(mapOf(PlatformIntentFactory.EXTRA_SMS_BODY to "I need help"), spec.extras)
    }
}
