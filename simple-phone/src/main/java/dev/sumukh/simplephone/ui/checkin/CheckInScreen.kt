package dev.sumukh.simplephone.ui.checkin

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.text.DateFormat
import java.util.Date

/** One-tap manual I'm OK check-in with truthful observer delivery status. */
@Composable
fun CheckInScreen(
    uiState: CheckInUiState,
    onIntent: (CheckInIntent) -> Unit,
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
                text = stringResource(R.string.screen_check_in),
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        val result = uiState.result
        when {
            uiState.checkingIn -> CheckingInContent()
            result != null -> CheckInConfirmation(result = result, onDone = { onIntent(CheckInIntent.Done) })
            else -> CheckInPrompt(onCheckIn = { onIntent(CheckInIntent.CheckIn) })
        }
    }
}

@Composable
private fun CheckInPrompt(onCheckIn: () -> Unit) {
    Text(
        text = stringResource(R.string.check_in_explanation),
        style = MaterialTheme.typography.bodyLarge,
    )
    Button(
        onClick = onCheckIn,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.primaryActionHeight)
                .testTag("check_in_button"),
        colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.checkIn, contentColor = Color.White),
    ) {
        Text(text = stringResource(R.string.screen_check_in), style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
private fun CheckingInContent() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
    ) {
        CircularProgressIndicator(color = SimplePhoneColors.checkIn)
        Text(
            text = stringResource(R.string.checking_in),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun CheckInConfirmation(
    result: ManualCheckInResult,
    onDone: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        Text(
            text = stringResource(R.string.checked_in_title),
            style = MaterialTheme.typography.headlineLarge,
            color = SimplePhoneColors.checkIn,
        )
        Text(
            text = stringResource(R.string.checked_in_at, formatTime(result.record.at)),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = result.deliveryCopy,
            style = MaterialTheme.typography.bodyLarge,
            color = if (result.observerReached) SimplePhoneColors.checkIn else SimplePhoneColors.onSurfaceMuted,
        )
        Button(
            onClick = onDone,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
        ) {
            Text(text = stringResource(R.string.done), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun formatTime(epochMs: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))
