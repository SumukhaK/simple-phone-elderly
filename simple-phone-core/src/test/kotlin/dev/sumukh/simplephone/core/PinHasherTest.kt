package dev.sumukh.simplephone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    private val hasher = Pbkdf2PinHasher(iterations = 1_000, keyLength = 256)

    @Test
    fun hashAndVerifyRoundTrip() {
        val hash = hasher.hash("1234")
        assertTrue(hasher.verify("1234", hash))
    }

    @Test
    fun wrongPinFailsVerification() {
        val hash = hasher.hash("1234")
        assertFalse(hasher.verify("4321", hash))
        assertFalse(hasher.verify("12345", hash))
    }

    @Test
    fun samePinProducesDifferentSaltsAndHashes() {
        val first = hasher.hash("1234")
        val second = hasher.hash("1234")
        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.hashBase64, second.hashBase64)
        assertTrue(hasher.verify("1234", first))
        assertTrue(hasher.verify("1234", second))
    }

    @Test
    fun hashDoesNotContainPlaintextPin() {
        val hash = hasher.hash("2468")
        assertFalse(hash.saltBase64.contains("2468"))
        assertFalse(hash.hashBase64.contains("2468"))
    }

    @Test
    fun invalidPinCannotBeHashed() {
        val invalidPins = listOf("123", "1234567", "12a4", "")
        for (pin in invalidPins) {
            val failed = runCatching { hasher.hash(pin) }.isFailure
            assertTrue("Expected hash to reject '$pin'", failed)
        }
    }

    @Test
    fun invalidPinFailsVerification() {
        val hash = hasher.hash("1234")
        assertFalse(hasher.verify("123", hash))
        assertFalse(hasher.verify("12a4", hash))
        assertFalse(hasher.verify("", hash))
    }

    @Test
    fun tamperedHashFailsVerification() {
        val hash = hasher.hash("1234")
        val tampered = hash.copy(hashBase64 = flipFirstCharacter(hash.hashBase64))
        assertFalse(hasher.verify("1234", tampered))
    }

    @Test
    fun malformedHashFailsVerificationWithoutThrowing() {
        val malformed = PinHash(saltBase64 = "not-base64!", hashBase64 = "also-bad!", iterations = 1_000, keyLength = 256)
        assertFalse(hasher.verify("1234", malformed))

        val zeroIterations = hasher.hash("1234").copy(iterations = 0)
        assertFalse(hasher.verify("1234", zeroIterations))
    }

    @Test
    fun defaultsMatchDesign() {
        assertEquals(120_000, Pbkdf2PinHasher.DEFAULT_ITERATIONS)
        assertEquals(256, Pbkdf2PinHasher.DEFAULT_KEY_LENGTH)
        assertEquals(16, Pbkdf2PinHasher.DEFAULT_SALT_LENGTH)
        assertEquals("PBKDF2WithHmacSHA256", Pbkdf2PinHasher.ALGORITHM)
    }

    @Test
    fun storedParametersAreUsedForVerification() {
        val hash = hasher.hash("1234")
        val other = Pbkdf2PinHasher(iterations = 2_000, keyLength = 256)
        assertTrue(other.verify("1234", hash))
    }

    private fun flipFirstCharacter(value: String): String {
        val first = if (value.first() == 'A') 'B' else 'A'
        return first + value.substring(1)
    }
}
