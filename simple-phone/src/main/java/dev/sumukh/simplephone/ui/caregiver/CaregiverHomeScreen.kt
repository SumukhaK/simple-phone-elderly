package dev.sumukh.simplephone.ui.caregiver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sumukh.simplephone.ui.navigation.Screen
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Caregiver home with health details, permission checklist and actions. */
@Composable
fun CaregiverHomeScreen(
    uiState: CaregiverUiState,
    onIntent: (CaregiverIntent) -> Unit,
    onNavigate: (Screen) -> Unit,
    onBack: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    onIntent(CaregiverIntent.Lock)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                            onIntent(CaregiverIntent.Activity)
                        }
                    }
                }.padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        CaregiverTopBar(onBack = onBack)
        CaregiverHealthSection(
            health = uiState.health,
            onRefresh = { onIntent(CaregiverIntent.RefreshHealth) },
        )
        CaregiverPermissionList(
            permissions = uiState.permissions,
            onFix = { permission -> onIntent(CaregiverIntent.FixPermission(permission)) },
        )
        CaregiverActionsSection(
            stopCompleted = uiState.stopCompleted,
            onNavigate = onNavigate,
            onRequestStop = { onIntent(CaregiverIntent.RequestStopCheckIn) },
        )
    }
    if (uiState.showStopConfirmation) {
        StopCheckInDialog(
            onConfirm = { onIntent(CaregiverIntent.ConfirmStopCheckIn) },
            onDismiss = { onIntent(CaregiverIntent.CancelStopCheckIn) },
        )
    }
}

/** Standalone permission checklist screen reached from caregiver home. */
@Composable
fun CaregiverPermissionsScreen(
    uiState: CaregiverUiState,
    onIntent: (CaregiverIntent) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        CaregiverTopBar(onBack = onBack)
        CaregiverPermissionList(
            permissions = uiState.permissions,
            onFix = { permission -> onIntent(CaregiverIntent.FixPermission(permission)) },
        )
    }
}
