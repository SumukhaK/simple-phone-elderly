package dev.sumukh.simplephone.ui.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.SetupStep
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Linear setup wizard from Welcome to Done. */
@Composable
fun SetupScreen(
    uiState: SetupUiState,
    onIntent: (SetupIntent) -> Unit,
    onDone: () -> Unit,
) {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            onIntent(SetupIntent.RefreshPermissions)
        }
    BackHandler { onIntent(SetupIntent.Back) }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        SetupTopBar(step = uiState.step, onBack = { onIntent(SetupIntent.Back) })
        SetupErrorBanner(uiState.errorMessage)
        SetupStepContent(
            uiState = uiState,
            onIntent = onIntent,
            onRequestRuntime = { permission ->
                if (permission == AppPermission.NOTIFICATIONS && Build.VERSION.SDK_INT < 33) {
                    onIntent(SetupIntent.FixPermission(permission))
                } else {
                    launcher.launch(runtimePermissions(permission))
                }
            },
            onDone = onDone,
        )
    }
    if (uiState.showExitConfirmation) {
        ExitSetupDialog(
            onConfirm = {
                onIntent(SetupIntent.ConfirmExit)
                onDone()
            },
            onDismiss = { onIntent(SetupIntent.CancelExit) },
        )
    }
}

@Composable
private fun SetupStepContent(
    uiState: SetupUiState,
    onIntent: (SetupIntent) -> Unit,
    onRequestRuntime: (AppPermission) -> Unit,
    onDone: () -> Unit,
) {
    when (uiState.step) {
        SetupStep.WELCOME -> WelcomeStep(onNext = { onIntent(SetupIntent.Next) })
        SetupStep.LANGUAGE ->
            LanguageStep(
                languageTag = uiState.languageTag,
                onSelect = { onIntent(SetupIntent.SelectLanguage(it)) },
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.PERMISSIONS ->
            PermissionsStep(
                permissions = uiState.permissions,
                onFix = { onIntent(SetupIntent.FixPermission(it)) },
                onRequestRuntime = onRequestRuntime,
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.CONTACTS ->
            ContactsStep(
                contacts = uiState.contacts,
                onAdd = { onIntent(SetupIntent.AddContact(it)) },
                onRemove = { onIntent(SetupIntent.RemoveContact(it)) },
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.APPS ->
            AppsStep(
                allowedApps = uiState.allowedApps,
                launchableApps = uiState.launchableApps,
                onAdd = { onIntent(SetupIntent.AddApp(it)) },
                onRemove = { onIntent(SetupIntent.RemoveApp(it)) },
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.PIN ->
            PinStep(
                pin = uiState.pin,
                pinConfirm = uiState.pinConfirm,
                onPin = { onIntent(SetupIntent.UpdatePin(it)) },
                onPinConfirm = { onIntent(SetupIntent.UpdatePinConfirm(it)) },
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.CHECK_IN ->
            CheckInStep(
                emergencyNumber = uiState.emergencyNumber,
                observerUrl = uiState.observerUrl,
                onEmergencyNumber = { onIntent(SetupIntent.UpdateEmergencyNumber(it)) },
                onObserverUrl = { onIntent(SetupIntent.UpdateObserverUrl(it)) },
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.VERIFY ->
            VerifyStep(
                health = uiState.health,
                isDefaultHome = uiState.isDefaultHome,
                degradedAcknowledged = uiState.degradedAcknowledged,
                onAcknowledge = { onIntent(SetupIntent.AcknowledgeDegraded) },
                onRequestDefaultHome = { onIntent(SetupIntent.RequestDefaultHome) },
                onRefresh = { onIntent(SetupIntent.RefreshHealth) },
                onNext = { onIntent(SetupIntent.Next) },
            )
        SetupStep.DONE -> DoneStep(onDone = onDone)
    }
}

private fun runtimePermissions(permission: AppPermission): Array<String> =
    when (permission) {
        AppPermission.NOTIFICATIONS -> arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        AppPermission.CALL_PHONE -> arrayOf(Manifest.permission.CALL_PHONE)
        AppPermission.SEND_SMS -> arrayOf(Manifest.permission.SEND_SMS)
        AppPermission.CONTACTS -> arrayOf(Manifest.permission.READ_CONTACTS)
        AppPermission.LOCATION -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        AppPermission.EXACT_ALARM, AppPermission.BATTERY_OPTIMIZATION -> emptyArray()
    }
