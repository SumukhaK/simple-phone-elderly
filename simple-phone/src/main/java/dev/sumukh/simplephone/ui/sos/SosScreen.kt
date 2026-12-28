package dev.sumukh.simplephone.ui.sos

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.SosState
import dev.sumukh.simplephone.core.SosStateMachine
import dev.sumukh.simplephone.ui.components.SosCountdown
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** SOS countdown, dispatch progress and result screen. */
@Composable
fun SosScreen(
    uiState: SosUiState,
    onIntent: (SosIntent) -> Unit,
    onBack: () -> Unit,
) {
    val inProgress = SosStateMachine.isInProgress(uiState.state)
    BackHandler {
        if (inProgress) onIntent(SosIntent.Cancel) else onBack()
    }
    when (val state = uiState.state) {
        SosState.Idle ->
            SosIdleContent(
                onStart = { onIntent(SosIntent.Start) },
                onStartTest = { onIntent(SosIntent.StartTest) },
                onBack = onBack,
            )
        is SosState.Countdown ->
            if (uiState.resumedFromProcessDeath) {
                SosResumeContent(
                    onRetry = { onIntent(SosIntent.Retry) },
                    onCancel = { onIntent(SosIntent.Cancel) },
                )
            } else {
                SosCountdown(
                    secondsRemaining = state.secondsRemaining,
                    primaryContactName = uiState.primaryContact?.name,
                    emergencyContactNames = uiState.emergencyContacts.map { it.name },
                    testMode = state.testMode,
                    onCancel = { onIntent(SosIntent.Cancel) },
                )
            }
        is SosState.Calling,
        is SosState.SmsSent,
        -> SosDispatchingContent(testMode = SosStateMachine.isTestMode(state))
        is SosState.Completed ->
            SosResultContent(
                uiState = uiState,
                onCallAgain = { onIntent(SosIntent.Start) },
                onDone = { onIntent(SosIntent.Done) },
            )
        SosState.Cancelled -> SosCancelledContent(onDone = { onIntent(SosIntent.Done) })
        is SosState.Failed ->
            SosFailedContent(
                reason = state.reason,
                onRetry = { onIntent(SosIntent.Retry) },
                onDone = { onIntent(SosIntent.Done) },
            )
    }
}

@Composable
private fun SosResultContent(
    uiState: SosUiState,
    onCallAgain: () -> Unit,
    onDone: () -> Unit,
) {
    val state = uiState.state as? SosState.Completed ?: return
    val result = uiState.dispatchResult
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        Text(
            text = stringResource(if (state.testMode) R.string.sos_test_complete_title else R.string.sos_sent_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        if (state.testMode) {
            Text(
                text = stringResource(R.string.sos_test_only),
                style = MaterialTheme.typography.titleLarge,
                color = SimplePhoneColors.emergency,
            )
        }
        if (result != null) {
            Text(text = callSummary(result), style = MaterialTheme.typography.bodyLarge)
            Text(text = smsSummary(result), style = MaterialTheme.typography.bodyLarge)
            Text(text = locationSummary(result), style = MaterialTheme.typography.bodyLarge)
        }
        Button(
            onClick = onCallAgain,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
        ) {
            Text(text = stringResource(R.string.sos_call_again), style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedButton(
            onClick = onDone,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.done), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun callSummary(result: SosDispatchResult): String =
    when {
        result.primaryContact == null -> stringResource(R.string.sos_no_contact_to_call)
        result.callSucceeded && result.callFallbackUsed ->
            stringResource(R.string.sos_opened_dialer_for, result.primaryContact.name)
        result.callSucceeded -> stringResource(R.string.sos_called, result.primaryContact.name)
        else -> stringResource(R.string.sos_call_failed, result.primaryContact.name)
    }

@Composable
private fun smsSummary(result: SosDispatchResult): String {
    val names = result.smsContacts.joinToString(", ") { it.name }
    return when {
        result.smsContacts.isEmpty() -> stringResource(R.string.sos_no_contacts_to_text)
        result.smsSucceeded && result.smsFallbackUsed ->
            stringResource(R.string.sos_opened_messaging_for, names)
        result.smsSucceeded -> stringResource(R.string.sos_texted, names)
        else -> stringResource(R.string.sos_sms_failed, names)
    }
}

@Composable
private fun locationSummary(result: SosDispatchResult): String =
    if (result.locationIncluded) {
        stringResource(R.string.sos_location_included)
    } else {
        stringResource(R.string.sos_location_unavailable)
    }
