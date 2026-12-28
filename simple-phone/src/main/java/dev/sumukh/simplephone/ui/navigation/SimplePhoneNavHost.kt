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
import dev.sumukh.simplephone.ui.contacts.CallFamilyScreen
import dev.sumukh.simplephone.ui.contacts.ContactsViewModel
import dev.sumukh.simplephone.ui.health.HealthDetailsScreen
import dev.sumukh.simplephone.ui.home.HomeScreen
import dev.sumukh.simplephone.ui.home.HomeViewModel
import dev.sumukh.simplephone.ui.messages.ComposeMessageScreen
import dev.sumukh.simplephone.ui.messages.MessagesIntent
import dev.sumukh.simplephone.ui.messages.MessagesScreen
import dev.sumukh.simplephone.ui.messages.MessagesViewModel
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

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
    BackHandler {
        val next = navigator.back()
        if (next != null) {
            navigator = next
        } else {
            Toast.makeText(context, pressHomeMessage, Toast.LENGTH_SHORT).show()
        }
    }
    when (val current = navigator.current) {
        Screen.Home ->
            HomeScreen(
                uiState = homeState,
                onIntent = homeViewModel::onIntent,
                onNavigate = { screen -> navigator = navigator.navigateTo(screen) },
            )
        Screen.HealthDetails ->
            HealthDetailsScreen(
                uiState = homeState,
                onIntent = homeViewModel::onIntent,
                onBack = { navigator.back()?.let { navigator = it } },
            )
        Screen.CallFamily ->
            CallFamilyScreen(
                uiState = contactsState,
                onIntent = contactsViewModel::onIntent,
                onBack = { navigator.back()?.let { navigator = it } },
            )
        Screen.Messages ->
            MessagesScreen(
                uiState = messagesState,
                onBack = { navigator.back()?.let { navigator = it } },
                onNewMessage = { navigator = navigator.navigateTo(Screen.ComposeMessage) },
                onOpenConversation = { contact ->
                    messagesViewModel.onIntent(MessagesIntent.SelectRecipient(contact))
                    navigator = navigator.navigateTo(Screen.ComposeMessage)
                },
            )
        Screen.ComposeMessage ->
            ComposeMessageScreen(
                uiState = messagesState,
                onIntent = messagesViewModel::onIntent,
                onBack = { navigator.back()?.let { navigator = it } },
            )
        else ->
            PlaceholderScreen(
                titleRes = current.titleRes(),
                onBack = { navigator.back()?.let { navigator = it } },
            )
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
