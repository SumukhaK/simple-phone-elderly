package dev.sumukh.simplephone.core

import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** A salted PBKDF2 PIN hash. Never contains the plaintext PIN. */
@Serializable
data class PinHash(
    val saltBase64: String,
    val hashBase64: String,
    val iterations: Int,
    val keyLength: Int,
)

/** Hashes and verifies caregiver PINs. */
interface PinHasher {
    fun hash(pin: String): PinHash

    fun verify(
        pin: String,
        hash: PinHash,
    ): Boolean
}

/**
 * PBKDF2WithHmacSHA256 PIN hasher with a random 16-byte salt and constant-time verification.
 */
class Pbkdf2PinHasher(
    private val iterations: Int = DEFAULT_ITERATIONS,
    private val keyLength: Int = DEFAULT_KEY_LENGTH,
    private val saltLength: Int = DEFAULT_SALT_LENGTH,
    private val random: SecureRandom = SecureRandom(),
) : PinHasher {
    init {
        require(iterations > 0) { "iterations must be positive" }
        require(keyLength > 0) { "keyLength must be positive" }
        require(saltLength > 0) { "saltLength must be positive" }
    }

    override fun hash(pin: String): PinHash {
        require(SetupValidator.validatePin(pin).isValid) { "PIN must be 4-6 digits" }
        val salt = ByteArray(saltLength)
        random.nextBytes(salt)
        val derived = derive(pin, salt, iterations, keyLength)
        val encoder = Base64.getEncoder()
        return PinHash(
            saltBase64 = encoder.encodeToString(salt),
            hashBase64 = encoder.encodeToString(derived),
            iterations = iterations,
            keyLength = keyLength,
        )
    }

    override fun verify(
        pin: String,
        hash: PinHash,
    ): Boolean {
        if (!SetupValidator.validatePin(pin).isValid) return false
        val salt = runCatching { Base64.getDecoder().decode(hash.saltBase64) }.getOrNull()
        val expected = runCatching { Base64.getDecoder().decode(hash.hashBase64) }.getOrNull()
        val parametersValid = hash.iterations > 0 && hash.keyLength > 0
        val derived =
            if (salt != null && expected != null && parametersValid) {
                runCatching { derive(pin, salt, hash.iterations, hash.keyLength) }.getOrNull()
            } else {
                null
            }
        return derived != null && MessageDigest.isEqual(derived, expected)
    }

    private fun derive(
        pin: String,
        salt: ByteArray,
        iterations: Int,
        keyLength: Int,
    ): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, keyLength)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val ALGORITHM = "PBKDF2WithHmacSHA256"
        const val DEFAULT_ITERATIONS = 120_000
        const val DEFAULT_KEY_LENGTH = 256
        const val DEFAULT_SALT_LENGTH = 16
    }
}
