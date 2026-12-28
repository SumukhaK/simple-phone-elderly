package dev.sumukh.simplephone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupValidatorTest {
    private fun contact(
        id: String,
        phone: String = "+919800000000",
        emergency: Boolean = false,
    ): Contact = Contact(id = id, name = "Contact $id", phoneNumber = phone, isEmergency = emergency)

    private fun app(packageName: String): AllowedApp = AllowedApp(packageName = packageName, label = packageName, order = 0)

    @Test
    fun contactsRequireAtLeastOneEmergencyContact() {
        val result = SetupValidator.validateContacts(listOf(contact("1"), contact("2")))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("emergency") })
    }

    @Test
    fun contactsAllowOneEmergencyAndUpToFiveTotal() {
        val contacts = listOf(contact("1", emergency = true)) + (2..5).map { contact(it.toString()) }
        assertEquals(ValidationResult.Valid, SetupValidator.validateContacts(contacts))
    }

    @Test
    fun contactsRejectMoreThanFiveFavourites() {
        val contacts = listOf(contact("1", emergency = true)) + (2..6).map { contact(it.toString()) }
        val result = SetupValidator.validateContacts(contacts)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("At most 5") })
    }

    @Test
    fun contactsRejectEmptyPhoneNumber() {
        val result =
            SetupValidator.validateContacts(
                listOf(contact("1", phone = "   ", emergency = true)),
            )
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("must not be empty") })
    }

    @Test
    fun contactsRejectInvalidPhoneNumber() {
        val result =
            SetupValidator.validateContacts(
                listOf(contact("1", phone = "abc", emergency = true)),
            )
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("at least 3 digits") })
    }

    @Test
    fun contactsAcceptFormattedPhoneNumbers() {
        val result =
            SetupValidator.validateContacts(
                listOf(contact("1", phone = "+91 (98) 000-000", emergency = true)),
            )
        assertEquals(ValidationResult.Valid, result)
    }

    @Test
    fun allowedAppsAllowUpToSixUniquePackages() {
        val apps = (1..6).map { app("com.example.app$it") }
        assertEquals(ValidationResult.Valid, SetupValidator.validateAllowedApps(apps))
    }

    @Test
    fun allowedAppsRejectMoreThanSix() {
        val apps = (1..7).map { app("com.example.app$it") }
        val result = SetupValidator.validateAllowedApps(apps)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("At most 6") })
    }

    @Test
    fun allowedAppsRejectDuplicatePackages() {
        val result = SetupValidator.validateAllowedApps(listOf(app("com.example.app"), app("com.example.app")))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("unique") })
    }

    @Test
    fun allowedAppsRejectBlankPackageName() {
        val result = SetupValidator.validateAllowedApps(listOf(app("   ")))
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("must not be empty") })
    }

    @Test
    fun pinAcceptsFourToSixDigits() {
        assertEquals(ValidationResult.Valid, SetupValidator.validatePin("1234"))
        assertEquals(ValidationResult.Valid, SetupValidator.validatePin("123456"))
    }

    @Test
    fun pinRejectsWrongLengthOrNonDigits() {
        assertFalse(SetupValidator.validatePin("123").isValid)
        assertFalse(SetupValidator.validatePin("1234567").isValid)
        assertFalse(SetupValidator.validatePin("12a4").isValid)
        assertFalse(SetupValidator.validatePin("").isValid)
    }

    @Test
    fun observerUrlAllowsHttpsAndLocalHttp() {
        assertEquals(ValidationResult.Valid, SetupValidator.validateObserverUrl(null))
        assertEquals(ValidationResult.Valid, SetupValidator.validateObserverUrl(""))
        assertEquals(ValidationResult.Valid, SetupValidator.validateObserverUrl("https://observer.example.com"))
        assertEquals(ValidationResult.Valid, SetupValidator.validateObserverUrl("http://127.0.0.1:8787"))
        assertEquals(ValidationResult.Valid, SetupValidator.validateObserverUrl("http://localhost:8787/checkin"))
    }

    @Test
    fun observerUrlRejectsRemoteHttpAndOtherSchemes() {
        assertFalse(SetupValidator.validateObserverUrl("http://observer.example.com").isValid)
        assertFalse(SetupValidator.validateObserverUrl("ftp://127.0.0.1").isValid)
        assertFalse(SetupValidator.validateObserverUrl("not a url").isValid)
        assertFalse(SetupValidator.validateObserverUrl("https://").isValid)
    }

    @Test
    fun emergencyNumberAllowsDigitsAndPlus() {
        assertEquals(ValidationResult.Valid, SetupValidator.validateEmergencyNumber("112"))
        assertEquals(ValidationResult.Valid, SetupValidator.validateEmergencyNumber("+91112"))
    }

    @Test
    fun emergencyNumberRejectsEmptyAndInvalidCharacters() {
        assertFalse(SetupValidator.validateEmergencyNumber("").isValid)
        assertFalse(SetupValidator.validateEmergencyNumber("   ").isValid)
        assertFalse(SetupValidator.validateEmergencyNumber("11 2").isValid)
        assertFalse(SetupValidator.validateEmergencyNumber("abc").isValid)
        assertFalse(SetupValidator.validateEmergencyNumber("+").isValid)
    }

    @Test
    fun languageTagAcceptsBcp47Tags() {
        assertEquals(ValidationResult.Valid, SetupValidator.validateLanguageTag("en"))
        assertEquals(ValidationResult.Valid, SetupValidator.validateLanguageTag("kn"))
        assertEquals(ValidationResult.Valid, SetupValidator.validateLanguageTag("kn-IN"))
        assertEquals(ValidationResult.Valid, SetupValidator.validateLanguageTag("en-US"))
    }

    @Test
    fun languageTagRejectsInvalidTags() {
        assertFalse(SetupValidator.validateLanguageTag("").isValid)
        assertFalse(SetupValidator.validateLanguageTag("e").isValid)
        assertFalse(SetupValidator.validateLanguageTag("en_US").isValid)
        assertFalse(SetupValidator.validateLanguageTag("123").isValid)
        assertFalse(SetupValidator.validateLanguageTag("english!").isValid)
    }
}
