package dev.sumukh.simplephone.ui.caregiver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.components.PinKeypad
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** PIN gate for the caregiver area with 72dp keypad and lockout message. */
@Composable
fun CaregiverPinScreen(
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
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                text = stringResource(R.string.screen_caregiver),
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        Text(
            text = stringResource(R.string.enter_caregiver_pin),
            style = MaterialTheme.typography.bodyLarge,
        )
        PinKeypad(
            pinLength = uiState.pinEntry.length,
            enabled = uiState.lockoutRemainingSeconds == 0,
            onDigit = { digit -> onIntent(CaregiverIntent.Digit(digit)) },
            onBackspace = { onIntent(CaregiverIntent.Backspace) },
            onOk = { onIntent(CaregiverIntent.SubmitPin) },
        )
        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = SimplePhoneColors.emergency,
            )
        }
    }
}
