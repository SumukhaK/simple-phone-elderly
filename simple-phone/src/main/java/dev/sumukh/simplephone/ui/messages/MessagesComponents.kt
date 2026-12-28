package dev.sumukh.simplephone.ui.messages

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

@Composable
internal fun MessagesTopBar(
    @StringRes titleRes: Int,
    onBack: () -> Unit,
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
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
internal fun SendOutcomeBanner(
    outcome: SendOutcome?,
    onDismiss: () -> Unit,
) {
    if (outcome == null) return
    val isError = outcome is SendOutcome.Error || outcome is SendOutcome.MissingRecipient || outcome is SendOutcome.EmptyMessage
    val text = outcomeText(outcome)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(vertical = SimplePhoneDimens.minGap),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) SimplePhoneColors.emergency else SimplePhoneColors.checkIn,
        )
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.dismiss))
        }
    }
}

@Composable
private fun outcomeText(outcome: SendOutcome): String =
    when (outcome) {
        SendOutcome.Sent -> stringResource(R.string.message_sent)
        SendOutcome.OpenedMessagingApp -> stringResource(R.string.opened_messaging_app)
        SendOutcome.MissingRecipient -> stringResource(R.string.choose_recipient)
        SendOutcome.EmptyMessage -> stringResource(R.string.type_message_first)
        is SendOutcome.Error -> outcome.message
    }
