package dev.sumukh.simplephone.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationTest {
    @Test
    fun homeIsTheInitialDestination() {
        assertEquals(Screen.Home, FlatNavigator().current)
    }

    @Test
    fun backFromHomeDoesNothing() {
        assertNull(FlatNavigator(Screen.Home).back())
    }

    @Test
    fun backFromEverySecondaryScreenReturnsHome() {
        val secondaryScreens =
            listOf(
                Screen.CallFamily,
                Screen.Messages,
                Screen.Emergency,
                Screen.Sos,
                Screen.CheckIn,
                Screen.Apps,
                Screen.Caregiver,
                Screen.HealthDetails,
                Screen.Setup,
            )
        for (screen in secondaryScreens) {
            val result = FlatNavigator(screen).back()
            assertEquals("Expected back from $screen to return Home", Screen.Home, result?.current)
        }
    }

    @Test
    fun backFromCaregiverSubScreensReturnsCaregiverHome() {
        val subScreens =
            listOf(
                Screen.CaregiverPermissions,
                Screen.CaregiverContacts,
                Screen.CaregiverApps,
                Screen.CaregiverAlerts,
                Screen.CaregiverTestSos,
                Screen.StopCheckIn,
            )
        for (screen in subScreens) {
            val result = FlatNavigator(screen).back()
            assertEquals("Expected back from $screen to return Caregiver", Screen.Caregiver, result?.current)
        }
    }

    @Test
    fun backFromComposeReturnsMessages() {
        assertEquals(Screen.Messages, FlatNavigator(Screen.ComposeMessage).back()?.current)
    }

    @Test
    fun navigateToReplacesCurrentScreen() {
        val navigator = FlatNavigator().navigateTo(Screen.CallFamily).navigateTo(Screen.Messages)
        assertEquals(Screen.Messages, navigator.current)
    }

    @Test
    fun backAfterNavigateReturnsHome() {
        val navigator = FlatNavigator().navigateTo(Screen.Apps)
        assertEquals(Screen.Home, navigator.back()?.current)
    }
}
