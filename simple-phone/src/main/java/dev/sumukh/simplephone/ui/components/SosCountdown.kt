package dev.sumukh.simplephone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.SosStateMachine
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Full-screen SOS countdown with a large Cancel button and live-region countdown. */
@Composable
fun SosCountdown(
    secondsRemaining: Int,
    primaryContactName: String?,
    emergencyContactNames: List<String>,
    testMode: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val callText =
        if (primaryContactName != null) {
            stringResource(R.string.sos_calling_in, primaryContactName, secondsRemaining)
        } else {
            stringResource(R.string.sos_calling_help_in, secondsRemaining)
        }
    val smsText =
        if (emergencyContactNames.isNotEmpty()) {
            " " + stringResource(R.string.sos_sms_to, emergencyContactNames.joinToString(", "))
        } else {
            ""
        }
    Column(
        modifier = modifier.fillMaxSize().padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (testMode) {
            Text(
                text = stringResource(R.string.sos_test_only),
                style = MaterialTheme.typography.titleLarge,
                color = SimplePhoneColors.emergency,
            )
        }
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { secondsRemaining / SosStateMachine.COUNTDOWN_SECONDS.toFloat() },
                modifier = Modifier.size(180.dp),
                strokeWidth = 12.dp,
                color = SimplePhoneColors.sos,
            )
            Text(
                text = secondsRemaining.toString(),
                style = MaterialTheme.typography.displayLarge,
                modifier =
                    Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = secondsRemaining.toString()
                    },
            )
        }
        Text(
            text = callText + smsText,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onCancel,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
            colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.sos, contentColor = Color.White),
        ) {
            Text(text = stringResource(R.string.sos_cancel), style = MaterialTheme.typography.headlineLarge)
        }
    }
}
