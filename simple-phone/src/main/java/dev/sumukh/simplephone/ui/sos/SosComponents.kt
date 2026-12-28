package dev.sumukh.simplephone.ui.sos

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

@Composable
internal fun SosTopBar(onBack: () -> Unit) {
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
            text = stringResource(R.string.screen_sos),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
internal fun SosIdleContent(
    onStart: () -> Unit,
    onStartTest: () -> Unit,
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
        SosTopBar(onBack = onBack)
        Text(
            text = stringResource(R.string.sos_idle_explanation),
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = onStart,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
            colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.sos, contentColor = Color.White),
        ) {
            Text(text = stringResource(R.string.sos_start), style = MaterialTheme.typography.headlineLarge)
        }
        OutlinedButton(
            onClick = onStartTest,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.sos_test), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
internal fun SosResumeContent(
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        Text(
            text = stringResource(R.string.sos_resume_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(R.string.sos_resume_explanation),
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = onRetry,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
            colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.sos, contentColor = Color.White),
        ) {
            Text(text = stringResource(R.string.sos_retry), style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedButton(
            onClick = onCancel,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.cancel), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
internal fun SosDispatchingContent(testMode: Boolean) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(SimplePhoneDimens.screenMargin),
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
        CircularProgressIndicator(modifier = Modifier.size(96.dp), color = SimplePhoneColors.sos)
        Text(
            text = stringResource(R.string.sos_dispatching),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
internal fun SosCancelledContent(onDone: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.sos_cancelled_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(R.string.sos_cancelled_explanation),
            style = MaterialTheme.typography.bodyLarge,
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

@Composable
internal fun SosFailedContent(
    reason: String,
    onRetry: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        Text(
            text = stringResource(R.string.sos_failed_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = reason,
            style = MaterialTheme.typography.bodyLarge,
            color = SimplePhoneColors.emergency,
        )
        Button(
            onClick = onRetry,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
        ) {
            Text(text = stringResource(R.string.sos_retry), style = MaterialTheme.typography.bodyLarge)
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
