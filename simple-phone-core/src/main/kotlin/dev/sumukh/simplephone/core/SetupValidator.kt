package dev.sumukh.simplephone.core

import java.net.URI

/** Result of validating one setup input. */
data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
) {
    companion object {
        val Valid = ValidationResult(isValid = true)

        fun invalid(vararg errors: String): ValidationResult = ValidationResult(isValid = false, errors = errors.toList())
    }
}

/** Pure validation for setup wizard inputs. */
object SetupValidator {
    const val MAX_FAVOURITES = 5
    const val MAX_ALLOWED_APPS = 6
    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 6

    private val PHONE_PATTERN = Regex("^[+0-9][0-9+\\-\\s()]*$")
    private val EMERGENCY_NUMBER_PATTERN = Regex("^\\+?[0-9]+$")
    private val LANGUAGE_TAG_PATTERN = Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*$")

    fun validateContact(contact: Contact): ValidationResult {
        val errors =
            buildList {
                if (contact.name.isBlank()) {
                    add("Contact name must not be empty")
                }
                addAll(validatePhoneNumber(contact.phoneNumber))
            }
        return toResult(errors)
    }

    fun validateContacts(contacts: List<Contact>): ValidationResult {
        val errors =
            buildList {
                if (contacts.none { it.isEmergency }) {
                    add("At least one emergency contact is required")
                }
                if (contacts.size > MAX_FAVOURITES) {
                    add("At most $MAX_FAVOURITES favourite contacts are allowed")
                }
                contacts.forEach { contact ->
                    addAll(validatePhoneNumber(contact.phoneNumber))
                }
            }
        return toResult(errors)
    }

    fun validateAllowedApps(apps: List<AllowedApp>): ValidationResult {
        val errors =
            buildList {
                if (apps.size > MAX_ALLOWED_APPS) {
                    add("At most $MAX_ALLOWED_APPS allowed apps are permitted")
                }
                if (apps.any { it.packageName.isBlank() }) {
                    add("Allowed app package names must not be empty")
                }
                val duplicates = apps.groupBy { it.packageName }.filterValues { it.size > 1 }.keys
                if (duplicates.isNotEmpty()) {
                    add("Allowed app package names must be unique: ${duplicates.joinToString()}")
                }
            }
        return toResult(errors)
    }

    fun validatePin(pin: String): ValidationResult {
        val errors =
            buildList {
                if (pin.length !in MIN_PIN_LENGTH..MAX_PIN_LENGTH) {
                    add("PIN must be $MIN_PIN_LENGTH-$MAX_PIN_LENGTH digits")
                }
                if (pin.any { !it.isDigit() }) {
                    add("PIN must contain digits only")
                }
            }
        return toResult(errors)
    }

    fun validateObserverUrl(url: String?): ValidationResult {
        if (url.isNullOrBlank()) return ValidationResult.Valid
        val uri = runCatching { URI(url.trim()) }.getOrNull()
        val host = uri?.host?.lowercase()
        val scheme = uri?.scheme?.lowercase()
        val valid =
            uri != null &&
                host != null &&
                (
                    scheme == "https" ||
                        (scheme == "http" && (host == "127.0.0.1" || host == "localhost"))
                )
        return if (valid) {
            ValidationResult.Valid
        } else {
            ValidationResult.invalid("Observer URL must use https:// or http://127.0.0.1 or http://localhost")
        }
    }

    fun validateEmergencyNumber(number: String): ValidationResult {
        val trimmed = number.trim()
        val valid = trimmed.isNotEmpty() && EMERGENCY_NUMBER_PATTERN.matches(trimmed)
        return if (valid) {
            ValidationResult.Valid
        } else {
            ValidationResult.invalid("Emergency number must be non-empty and contain only digits or +")
        }
    }

    fun validateLanguageTag(tag: String): ValidationResult {
        val valid = LANGUAGE_TAG_PATTERN.matches(tag.trim())
        return if (valid) {
            ValidationResult.Valid
        } else {
            ValidationResult.invalid("Language tag must be a valid BCP-47 tag such as en or kn-IN")
        }
    }

    private fun validatePhoneNumber(number: String): List<String> =
        when {
            number.isBlank() -> listOf("Contact phone numbers must not be empty")
            !isValidPhone(number) ->
                listOf("Contact phone numbers must contain at least 3 digits and only digits, +, -, spaces or parentheses")
            else -> emptyList()
        }

    private fun isValidPhone(number: String): Boolean {
        val trimmed = number.trim()
        return PHONE_PATTERN.matches(trimmed) && trimmed.count { it.isDigit() } >= 3
    }

    private fun toResult(errors: List<String>): ValidationResult =
        if (errors.isEmpty()) ValidationResult.Valid else ValidationResult(isValid = false, errors = errors)
}
