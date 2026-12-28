package dev.sumukh.simplephone.ui.caregiver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Caregiver alerts settings: observer URL, SMS, cooldown and test alert. */
@Composable
fun CaregiverAlertsScreen(
    uiState: CaregiverAlertsUiState,
    onIntent: (CaregiverAlertsIntent) -> Unit,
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
        Text(
            text = stringResource(R.string.caregiver_alerts_explanation),
            style = MaterialTheme.typography.bodyLarge,
        )
        AlertsFormFields(uiState = uiState, onIntent = onIntent)
        AlertsMessages(uiState = uiState)
        AlertsButtons(onIntent = onIntent)
    }
}

@Composable
private fun AlertsFormFields(
    uiState: CaregiverAlertsUiState,
    onIntent: (CaregiverAlertsIntent) -> Unit,
) {
    OutlinedTextField(
        value = uiState.observerUrl,
        onValueChange = { onIntent(CaregiverAlertsIntent.UpdateObserverUrl(it)) },
        label = { Text(text = stringResource(R.string.observer_url_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = uiState.smsEnabled,
            onCheckedChange = { onIntent(CaregiverAlertsIntent.UpdateSmsEnabled(it)) },
            modifier = Modifier.heightIn(min = SimplePhoneDimens.minTouchTarget),
        )
        Text(
            text = stringResource(R.string.caregiver_sms_label),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    OutlinedTextField(
        value = uiState.caregiverPhoneNumber,
        onValueChange = { onIntent(CaregiverAlertsIntent.UpdateCaregiverPhoneNumber(it)) },
        label = { Text(text = stringResource(R.string.caregiver_phone_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = uiState.cooldownMinutes,
        onValueChange = { onIntent(CaregiverAlertsIntent.UpdateCooldownMinutes(it)) },
        label = { Text(text = stringResource(R.string.alert_cooldown_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AlertsMessages(uiState: CaregiverAlertsUiState) {
    uiState.errorMessage?.let { message ->
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = SimplePhoneColors.emergency,
        )
    }
    if (uiState.saved) {
        Text(
            text = stringResource(R.string.saved),
            style = MaterialTheme.typography.bodyLarge,
            color = SimplePhoneColors.checkIn,
        )
    }
    uiState.testAlertStatus?.let { status ->
        val messageRes =
            if (status == TestAlertStatus.SENT) R.string.test_alert_sent else R.string.test_alert_failed
        val color = if (status == TestAlertStatus.SENT) SimplePhoneColors.checkIn else SimplePhoneColors.emergency
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyLarge,
            color = color,
        )
    }
}

@Composable
private fun AlertsButtons(onIntent: (CaregiverAlertsIntent) -> Unit) {
    Button(
        onClick = { onIntent(CaregiverAlertsIntent.Save) },
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
    ) {
        Text(text = stringResource(R.string.save), style = MaterialTheme.typography.bodyLarge)
    }
    Button(
        onClick = { onIntent(CaregiverAlertsIntent.SendTestAlert) },
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
    ) {
        Text(text = stringResource(R.string.test_alert), style = MaterialTheme.typography.bodyLarge)
    }
}
