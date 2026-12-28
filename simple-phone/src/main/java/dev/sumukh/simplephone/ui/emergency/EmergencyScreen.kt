package dev.sumukh.simplephone.ui.emergency

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Emergency screen with a configurable number and a confirmation modal. */
@Composable
fun EmergencyScreen(
    uiState: EmergencyUiState,
    onIntent: (EmergencyIntent) -> Unit,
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
        EmergencyTopBar(onBack = onBack)
        Text(
            text = stringResource(R.string.emergency_number_label),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = uiState.emergencyNumber,
            style = MaterialTheme.typography.displayLarge,
            color = SimplePhoneColors.emergency,
        )
        Text(
            text = stringResource(R.string.emergency_explanation),
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = { onIntent(EmergencyIntent.RequestCall) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
            colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.emergency, contentColor = Color.White),
        ) {
            Text(
                text = stringResource(R.string.call_emergency_number, uiState.emergencyNumber),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        OutlinedButton(
            onClick = onBack,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.cancel), style = MaterialTheme.typography.bodyLarge)
        }
        EmergencyOutcomeBanner(
            outcome = uiState.callOutcome,
            onDismiss = { onIntent(EmergencyIntent.ClearOutcome) },
            onDone = onBack,
        )
    }
    if (uiState.showConfirmation) {
        EmergencyConfirmationDialog(
            number = uiState.emergencyNumber,
            onConfirm = { onIntent(EmergencyIntent.ConfirmCall) },
            onDismiss = {
                onIntent(EmergencyIntent.Cancel)
                onBack()
            },
        )
    }
}

@Composable
private fun EmergencyTopBar(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(SimplePhoneDimens.minTouchTarget),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back),
            )
        }
        Text(
            text = stringResource(R.string.screen_emergency),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
private fun EmergencyConfirmationDialog(
    number: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.emergency_confirm_title)) },
        text = { Text(text = stringResource(R.string.emergency_confirm_body, number)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.primaryActionHeight),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.emergency, contentColor = Color.White),
            ) {
                Text(text = stringResource(R.string.call_emergency_number, number))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                        .focusRequester(cancelFocus)
                        .testTag("emergency_cancel_dialog"),
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun EmergencyOutcomeBanner(
    outcome: EmergencyCallOutcome?,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    if (outcome == null) return
    val isError = outcome is EmergencyCallOutcome.Error
    val text =
        when (outcome) {
            EmergencyCallOutcome.Called -> stringResource(R.string.emergency_calling)
            EmergencyCallOutcome.OpenedDialer -> stringResource(R.string.emergency_opened_dialer)
            is EmergencyCallOutcome.Error -> outcome.message
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isError) SimplePhoneColors.emergency else SimplePhoneColors.checkIn,
        )
        Button(
            onClick = onDone,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.done), style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedButton(
            onClick = onDismiss,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.dismiss), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
