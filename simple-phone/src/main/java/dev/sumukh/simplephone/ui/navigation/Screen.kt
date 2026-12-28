package dev.sumukh.simplephone.ui.navigation

/** Flat navigation destinations. Home is the root. */
sealed interface Screen {
    data object Home : Screen

    data object CallFamily : Screen

    data object Messages : Screen

    data object ComposeMessage : Screen

    data object Emergency : Screen

    data object Sos : Screen

    data object CheckIn : Screen

    data object Apps : Screen

    data object Caregiver : Screen

    data object HealthDetails : Screen

    data object Setup : Screen

    data object CaregiverPermissions : Screen

    data object CaregiverContacts : Screen

    data object CaregiverApps : Screen

    data object CaregiverAlerts : Screen

    data object CaregiverTestSos : Screen

    data object StopCheckIn : Screen
}

/** Pure flat navigator: back from a secondary screen returns to its parent (Home by default). */
data class FlatNavigator(
    val current: Screen = Screen.Home,
) {
    fun navigateTo(screen: Screen): FlatNavigator = copy(current = screen)

    fun back(): FlatNavigator? {
        val target = parentOf(current) ?: return null
        return copy(current = target)
    }

    companion object {
        fun parentOf(screen: Screen): Screen? =
            when (screen) {
                Screen.Home -> null
                Screen.CaregiverPermissions,
                Screen.CaregiverContacts,
                Screen.CaregiverApps,
                Screen.CaregiverAlerts,
                Screen.CaregiverTestSos,
                Screen.StopCheckIn,
                -> Screen.Caregiver
                Screen.ComposeMessage -> Screen.Messages
                else -> Screen.Home
            }
    }
}
