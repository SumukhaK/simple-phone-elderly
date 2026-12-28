package dev.sumukh.simplephone.ui.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.di.AppContainer
import dev.sumukh.simplephone.ui.apps.AppsScreen
import dev.sumukh.simplephone.ui.apps.AppsUiState
import dev.sumukh.simplephone.ui.apps.AppsViewModel
import dev.sumukh.simplephone.ui.caregiver.CaregiverAlertsScreen
import dev.sumukh.simplephone.ui.caregiver.CaregiverAlertsUiState
import dev.sumukh.simplephone.ui.caregiver.CaregiverAlertsViewModel
import dev.sumukh.simplephone.ui.caregiver.CaregiverHomeScreen
import dev.sumukh.simplephone.ui.caregiver.CaregiverPermissionsScreen
import dev.sumukh.simplephone.ui.caregiver.CaregiverPinScreen
import dev.sumukh.simplephone.ui.caregiver.CaregiverUiState
import dev.sumukh.simplephone.ui.caregiver.CaregiverViewModel
import dev.sumukh.simplephone.ui.checkin.CheckInIntent
import dev.sumukh.simplephone.ui.checkin.CheckInScreen
import dev.sumukh.simplephone.ui.checkin.CheckInUiState
import dev.sumukh.simplephone.ui.checkin.CheckInViewModel
import dev.sumukh.simplephone.ui.contacts.CallFamilyScreen
import dev.sumukh.simplephone.ui.contacts.ContactsUiState
import dev.sumukh.simplephone.ui.contacts.ContactsViewModel
import dev.sumukh.simplephone.ui.emergency.EmergencyScreen
import dev.sumukh.simplephone.ui.emergency.EmergencyUiState
import dev.sumukh.simplephone.ui.emergency.EmergencyViewModel
import dev.sumukh.simplephone.ui.health.HealthDetailsScreen
import dev.sumukh.simplephone.ui.home.HomeScreen
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.home.HomeViewModel
import dev.sumukh.simplephone.ui.messages.ComposeMessageScreen
import dev.sumukh.simplephone.ui.messages.MessagesIntent
import dev.sumukh.simplephone.ui.messages.MessagesScreen
import dev.sumukh.simplephone.ui.messages.MessagesUiState
import dev.sumukh.simplephone.ui.messages.MessagesViewModel
import dev.sumukh.simplephone.ui.setup.SetupScreen
import dev.sumukh.simplephone.ui.setup.SetupUiState
import dev.sumukh.simplephone.ui.setup.SetupViewModel
import dev.sumukh.simplephone.ui.sos.SosScreen
import dev.sumukh.simplephone.ui.sos.SosUiState
import dev.sumukh.simplephone.ui.sos.SosViewModel
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

private data class ScreenHost(
    val homeState: HomeUiState,
    val homeViewModel: HomeViewModel,
    val contactsState: ContactsUiState,
    val contactsViewModel: ContactsViewModel,
    val messagesState: MessagesUiState,
    val messagesViewModel: MessagesViewModel,
    val emergencyState: EmergencyUiState,
    val emergencyViewModel: EmergencyViewModel,
    val sosState: SosUiState,
    val sosViewModel: SosViewModel,
    val checkInState: CheckInUiState,
    val checkInViewModel: CheckInViewModel,
    val appsState: AppsUiState,
    val appsViewModel: AppsViewModel,
    val caregiverState: CaregiverUiState,
    val caregiverViewModel: CaregiverViewModel,
    val alertsState: CaregiverAlertsUiState,
    val alertsViewModel: CaregiverAlertsViewModel,
    val setupState: SetupUiState,
    val setupViewModel: SetupViewModel,
    val onNavigate: (Screen) -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun SimplePhoneNavHost(container: AppContainer) {
    var navigator by remember { mutableStateOf(FlatNavigator()) }
    val context = LocalContext.current
    val pressHomeMessage = stringResource(R.string.press_home)
    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val contactsViewModel: ContactsViewModel = viewModel(factory = ContactsViewModel.factory(container))
    val contactsState by contactsViewModel.uiState.collectAsStateWithLifecycle()
    val messagesViewModel: MessagesViewModel = viewModel(factory = MessagesViewModel.factory(container))
    val messagesState by messagesViewModel.uiState.collectAsStateWithLifecycle()
    val emergencyViewModel: EmergencyViewModel = viewModel(factory = EmergencyViewModel.factory(container))
    val emergencyState by emergencyViewModel.uiState.collectAsStateWithLifecycle()
    val sosViewModel: SosViewModel = viewModel(factory = SosViewModel.factory(container))
    val sosState by sosViewModel.uiState.collectAsStateWithLifecycle()
    val checkInViewModel: CheckInViewModel = viewModel(factory = CheckInViewModel.factory(container))
    val checkInState by checkInViewModel.uiState.collectAsStateWithLifecycle()
    val appsViewModel: AppsViewModel = viewModel(factory = AppsViewModel.factory(container))
    val appsState by appsViewModel.uiState.collectAsStateWithLifecycle()
    val caregiverViewModel: CaregiverViewModel = viewModel(factory = CaregiverViewModel.factory(container))
    val caregiverState by caregiverViewModel.uiState.collectAsStateWithLifecycle()
    val alertsViewModel: CaregiverAlertsViewModel = viewModel(factory = CaregiverAlertsViewModel.factory(container))
    val alertsState by alertsViewModel.uiState.collectAsStateWithLifecycle()
    val setupViewModel: SetupViewModel = viewModel(factory = SetupViewModel.factory(container))
    val setupState by setupViewModel.uiState.collectAsStateWithLifecycle()
    BackHandler {
        val next = navigator.back()
        if (next != null) {
            navigator = next
        } else {
            Toast.makeText(context, pressHomeMessage, Toast.LENGTH_SHORT).show()
        }
    }
    val host =
        ScreenHost(
            homeState = homeState,
            homeViewModel = homeViewModel,
            contactsState = contactsState,
            contactsViewModel = contactsViewModel,
            messagesState = messagesState,
            messagesViewModel = messagesViewModel,
            emergencyState = emergencyState,
            emergencyViewModel = emergencyViewModel,
            sosState = sosState,
            sosViewModel = sosViewModel,
            checkInState = checkInState,
            checkInViewModel = checkInViewModel,
            appsState = appsState,
            appsViewModel = appsViewModel,
            caregiverState = caregiverState,
            caregiverViewModel = caregiverViewModel,
            alertsState = alertsState,
            alertsViewModel = alertsViewModel,
            setupState = setupState,
            setupViewModel = setupViewModel,
            onNavigate = { screen -> navigator = navigator.navigateTo(screen) },
            onBack = { navigator.back()?.let { navigator = it } },
        )
    ScreenContent(screen = navigator.current, host = host)
}

@Composable
private fun ScreenContent(
    screen: Screen,
    host: ScreenHost,
) {
    when (screen) {
        Screen.Caregiver,
        Screen.CaregiverPermissions,
        Screen.CaregiverContacts,
        Screen.CaregiverApps,
        Screen.CaregiverAlerts,
        Screen.CaregiverTestSos,
        Screen.StopCheckIn,
        Screen.Setup,
        -> CaregiverScreenContent(screen = screen, host = host)
        else -> PrimaryScreenContent(screen = screen, host = host)
    }
}

@Composable
private fun PrimaryScreenContent(
    screen: Screen,
    host: ScreenHost,
) {
    when (screen) {
        Screen.Home ->
            HomeScreen(
                uiState = host.homeState,
                onIntent = host.homeViewModel::onIntent,
                onNavigate = host.onNavigate,
            )
        Screen.HealthDetails ->
            HealthDetailsScreen(
                uiState = host.homeState,
                onIntent = host.homeViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.CallFamily ->
            CallFamilyScreen(
                uiState = host.contactsState,
                onIntent = host.contactsViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.Messages ->
            MessagesScreen(
                uiState = host.messagesState,
                onBack = host.onBack,
                onNewMessage = { host.onNavigate(Screen.ComposeMessage) },
                onOpenConversation = { contact ->
                    host.messagesViewModel.onIntent(MessagesIntent.SelectRecipient(contact))
                    host.onNavigate(Screen.ComposeMessage)
                },
            )
        Screen.ComposeMessage ->
            ComposeMessageScreen(
                uiState = host.messagesState,
                onIntent = host.messagesViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.Emergency ->
            EmergencyScreen(
                uiState = host.emergencyState,
                onIntent = host.emergencyViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.Sos ->
            SosScreen(
                uiState = host.sosState,
                onIntent = host.sosViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.CheckIn ->
            CheckInScreen(
                uiState = host.checkInState,
                onIntent = { intent ->
                    host.checkInViewModel.onIntent(intent)
                    if (intent == CheckInIntent.Done) {
                        host.homeViewModel.refresh()
                        host.onBack()
                    }
                },
                onBack = {
                    host.homeViewModel.refresh()
                    host.onBack()
                },
            )
        Screen.Apps ->
            AppsScreen(
                uiState = host.appsState,
                onIntent = host.appsViewModel::onIntent,
                onBack = host.onBack,
            )
        else -> PlaceholderScreen(titleRes = screen.titleRes(), onBack = host.onBack)
    }
}

@Composable
private fun CaregiverScreenContent(
    screen: Screen,
    host: ScreenHost,
) {
    when (screen) {
        Screen.Caregiver ->
            if (host.caregiverState.locked) {
                CaregiverPinScreen(
                    uiState = host.caregiverState,
                    onIntent = host.caregiverViewModel::onIntent,
                    onBack = host.onBack,
                )
            } else {
                CaregiverHomeScreen(
                    uiState = host.caregiverState,
                    onIntent = host.caregiverViewModel::onIntent,
                    onNavigate = host.onNavigate,
                    onBack = host.onBack,
                )
            }
        Screen.CaregiverPermissions ->
            CaregiverPermissionsScreen(
                uiState = host.caregiverState,
                onIntent = host.caregiverViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.CaregiverContacts ->
            CallFamilyScreen(
                uiState = host.contactsState,
                onIntent = host.contactsViewModel::onIntent,
                onBack = host.onBack,
                caregiverMode = true,
            )
        Screen.CaregiverApps ->
            AppsScreen(
                uiState = host.appsState,
                onIntent = host.appsViewModel::onIntent,
                onBack = host.onBack,
                caregiverMode = true,
            )
        Screen.CaregiverAlerts ->
            CaregiverAlertsScreen(
                uiState = host.alertsState,
                onIntent = host.alertsViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.CaregiverTestSos ->
            SosScreen(
                uiState = host.sosState,
                onIntent = host.sosViewModel::onIntent,
                onBack = host.onBack,
            )
        Screen.Setup ->
            SetupScreen(
                uiState = host.setupState,
                onIntent = host.setupViewModel::onIntent,
                onDone = { host.onNavigate(Screen.Home) },
            )
        else -> PlaceholderScreen(titleRes = screen.titleRes(), onBack = host.onBack)
    }
}

@StringRes
private fun Screen.titleRes(): Int = screenTitles.getValue(this)

private val screenTitles: Map<Screen, Int> =
    mapOf(
        Screen.Home to R.string.home_placeholder,
        Screen.CallFamily to R.string.screen_call_family,
        Screen.Messages to R.string.screen_messages,
        Screen.ComposeMessage to R.string.new_message,
        Screen.Emergency to R.string.screen_emergency,
        Screen.Sos to R.string.screen_sos,
        Screen.CheckIn to R.string.screen_check_in,
        Screen.Apps to R.string.screen_apps,
        Screen.Caregiver to R.string.screen_caregiver,
        Screen.HealthDetails to R.string.screen_health_details,
        Screen.Setup to R.string.screen_setup,
        Screen.CaregiverPermissions to R.string.screen_caregiver_permissions,
        Screen.CaregiverContacts to R.string.screen_caregiver_contacts,
        Screen.CaregiverApps to R.string.screen_caregiver_apps,
        Screen.CaregiverAlerts to R.string.screen_caregiver_alerts,
        Screen.CaregiverTestSos to R.string.screen_caregiver_test_sos,
        Screen.StopCheckIn to R.string.screen_stop_check_in,
    )

@Composable
private fun PlaceholderScreen(
    @StringRes titleRes: Int,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineLarge,
        )
        Button(onClick = onBack) {
            Text(text = stringResource(R.string.back))
        }
    }
}
