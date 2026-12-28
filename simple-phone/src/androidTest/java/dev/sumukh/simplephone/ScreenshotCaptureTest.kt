package dev.sumukh.simplephone

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
        capture("01-home-screen", "Call Family")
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
        capture("02-call-family", "Meera")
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
        capture("03-sos-countdown", "CANCEL")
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
        capture("04-caregiver-dashboard", "Permissions")
    }

    private fun capture(
        name: String,
        readyText: String,
    ) {
        composeRule.onNodeWithText(readyText).assertIsDisplayed()
        composeRule.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        SystemClock.sleep(500)
        val bitmap =
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                ?: error("Screenshot $name was null")
        val dirs = screenshotDirs()
        assertTrue("No screenshot directory available", dirs.isNotEmpty())
        dirs.forEach { dir ->
            val file = File(dir, "$name.png")
            val written =
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            assertTrue("Screenshot $name was not written to ${file.absolutePath}", written && file.length() > 0L)
        }
        saveToMediaStore(name, bitmap)
        Log.i("ScreenshotCapture", "Saved $name to ${dirs.joinToString { it.absolutePath }} and MediaStore")
    }

    private fun saveToMediaStore(
        name: String,
        bitmap: Bitmap,
    ) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SimplePhone")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val uri =
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry for $name")
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: error("Could not open MediaStore output stream for $name")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
    }

    private fun screenshotDirs(): List<File> {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val candidates =
            buildList {
                val argument = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
                if (!argument.isNullOrBlank()) add(File(argument))
                instrumentation.targetContext.getExternalMediaDirs().firstOrNull()?.let {
                    add(File(it, "additional_test_output"))
                }
                instrumentation.targetContext.getExternalFilesDir(null)?.let {
                    add(File(it, "additional_test_output"))
                }
            }
        return candidates.filter { it.mkdirs() || it.isDirectory }
    }
}
