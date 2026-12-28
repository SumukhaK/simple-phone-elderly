package dev.sumukh.simplephone.ui.health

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.FixAction
import dev.sumukh.simplephone.ui.components.StatusCard
import dev.sumukh.simplephone.ui.home.HomeIntent
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.text.DateFormat
import java.util.Date

/** Parent-friendly protection details with plain-language reasons and Fix actions. */
@Composable
fun HealthDetailsScreen(
    uiState: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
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
                text = stringResource(R.string.screen_health_details),
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        StatusCard(
            state = uiState.state,
            copy = uiState.statusCopy,
            lastCheckInAt = uiState.lastCheckInAt,
            onAction = { onIntent(HomeIntent.CheckAgain) },
        )
        if (uiState.reasons.isNotEmpty()) {
            Text(
                text = stringResource(R.string.what_is_wrong),
                style = MaterialTheme.typography.titleLarge,
            )
            uiState.reasons.forEachIndexed { index, reason ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${index + 1}. ${reason.caregiverText}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = reason.parentText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (reason.fixAction != FixAction.NONE) {
                        Button(
                            onClick = { onIntent(HomeIntent.Fix(reason.fixAction)) },
                            modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                        ) {
                            Text(text = stringResource(R.string.status_fix))
                        }
                    }
                }
            }
        }
        uiState.nextExpectedAt?.let { next ->
            Text(
                text = stringResource(R.string.next_expected, formatTime(next)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        OutlinedButton(
            onClick = { onIntent(HomeIntent.CheckAgain) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.status_check_again), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun formatTime(epochMs: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))
