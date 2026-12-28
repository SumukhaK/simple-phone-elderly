package dev.sumukh.simplephone

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.core.SosState
import dev.sumukh.simplephone.ui.caregiver.CaregiverHomeScreen
import dev.sumukh.simplephone.ui.caregiver.CaregiverUiState
import dev.sumukh.simplephone.ui.caregiver.PermissionCheckItem
import dev.sumukh.simplephone.ui.contacts.CallFamilyScreen
import dev.sumukh.simplephone.ui.contacts.ContactsUiState
import dev.sumukh.simplephone.ui.home.HomeScreen
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.sos.SosScreen
import dev.sumukh.simplephone.ui.sos.SosUiState
import dev.sumukh.simplephone.ui.theme.SimplePhoneTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/** Captures README screenshots on the CI emulator and writes them to AGP's additional test output dir. */
@RunWith(AndroidJUnit4::class)
class ScreenshotCaptureTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val contacts =
        listOf(
            Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0),
            Contact(id = "2", name = "Ravi", phoneNumber = "+919800000002", priority = 1),
            Contact(id = "3", name = "Anita", phoneNumber = "+919800000003", priority = 2),
        )

    private fun homeState(): HomeUiState =
        HomeUiState(
            state = ProtectionState.PROTECTED,
            statusCopy = ProtectionStateMapper.statusCopy(ProtectionState.PROTECTED),
            lastCheckInAt = 1_700_000_000_000L,
            nextExpectedAt = 1_700_003_600_000L,
            foregroundServiceRunning = true,
            loading = false,
        )

    private fun caregiverState(): CaregiverUiState =
        CaregiverUiState(
            locked = false,
            health = homeState(),
            permissions =
                listOf(
                    PermissionCheckItem(AppPermission.NOTIFICATIONS, granted = true),
                    PermissionCheckItem(AppPermission.EXACT_ALARM, granted = true),
                    PermissionCheckItem(AppPermission.BATTERY_OPTIMIZATION, granted = true),
                    PermissionCheckItem(AppPermission.CALL_PHONE, granted = true),
                ),
        )

    @Test
    fun captureHomeScreen() {
        composeRule.setContent {
            SimplePhoneTheme {
                HomeScreen(uiState = homeState(), onIntent = {}, onNavigate = {})
            }
        }
        capture("01-home-screen")
    }

    @Test
    fun captureCallFamilyScreen() {
        composeRule.setContent {
            SimplePhoneTheme {
                CallFamilyScreen(
                    uiState = ContactsUiState(contacts = contacts, loading = false),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        capture("02-call-family")
    }

    @Test
    fun captureSosCountdownScreen() {
        composeRule.setContent {
            SimplePhoneTheme {
                SosScreen(
                    uiState =
                        SosUiState(
                            state = SosState.Countdown(secondsRemaining = 5),
                            primaryContact = contacts.first(),
                            emergencyContacts = contacts.filter { it.isEmergency },
                        ),
                    onIntent = {},
                    onBack = {},
                )
            }
        }
        capture("03-sos-countdown")
    }

    @Test
    fun captureCaregiverDashboard() {
        composeRule.setContent {
            SimplePhoneTheme {
                CaregiverHomeScreen(
                    uiState = caregiverState(),
                    onIntent = {},
                    onNavigate = {},
                    onBack = {},
                )
            }
        }
        capture("04-caregiver-dashboard")
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val bitmap =
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                ?: error("Screenshot $name was null")
        val file = File(screenshotDir(), "$name.png")
        val written =
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        assertTrue("Screenshot $name was not written", written && file.length() > 0L)
    }

    private fun screenshotDir(): File {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val argument = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val dir =
            if (argument.isNullOrBlank()) {
                File(instrumentation.targetContext.getExternalMediaDirs().first(), "additional_test_output")
            } else {
                File(argument)
            }
        dir.mkdirs()
        return dir
    }
}
