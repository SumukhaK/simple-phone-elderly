package dev.sumukh.simplephone.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.ui.components.AppTile
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Caregiver-approved app grid with an optional allowlist editor. */
@Composable
fun AppsScreen(
    uiState: AppsUiState,
    onIntent: (AppsIntent) -> Unit,
    onBack: () -> Unit,
    caregiverMode: Boolean = false,
) {
    var pendingRemoval by remember { mutableStateOf<AllowedApp?>(null) }
    val fontScale = LocalDensity.current.fontScale
    val columns = if (fontScale >= 1.5f) 1 else 2
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        AppsTopBar(onBack = onBack)
        uiState.errorMessage?.let { message ->
            ErrorBanner(message = message, onDismiss = { onIntent(AppsIntent.DismissError) })
        }
        if (uiState.allowedApps.isEmpty() && !uiState.loading) {
            Text(text = stringResource(R.string.no_apps), style = MaterialTheme.typography.bodyLarge)
        }
        AppGrid(
            apps = uiState.allowedApps,
            columns = columns,
            onLaunch = { app -> onIntent(AppsIntent.Launch(app)) },
            onRemove =
                if (caregiverMode) {
                    { app -> pendingRemoval = app }
                } else {
                    null
                },
        )
        if (caregiverMode) {
            AddAppsSection(
                allowedApps = uiState.allowedApps,
                launchableApps = uiState.launchableApps,
                onAdd = { app -> onIntent(AppsIntent.Add(app)) },
            )
        }
    }
    pendingRemoval?.let { app ->
        RemoveAppDialog(
            app = app,
            onConfirm = {
                pendingRemoval = null
                onIntent(AppsIntent.Remove(app.packageName))
            },
            onDismiss = { pendingRemoval = null },
        )
    }
}

@Composable
private fun AppsTopBar(onBack: () -> Unit) {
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
            text = stringResource(R.string.screen_apps),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
private fun AppGrid(
    apps: List<AllowedApp>,
    columns: Int,
    onLaunch: (AllowedApp) -> Unit,
    onRemove: ((AllowedApp) -> Unit)?,
) {
    apps.chunked(columns).forEach { rowApps ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
        ) {
            rowApps.forEach { app ->
                AppTile(
                    app = app,
                    onClick = { onLaunch(app) },
                    onRemove = onRemove?.let { callback -> { callback(app) } },
                    modifier = Modifier.weight(1f),
                )
            }
            if (rowApps.size < columns) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AddAppsSection(
    allowedApps: List<AllowedApp>,
    launchableApps: List<AllowedApp>,
    onAdd: (AllowedApp) -> Unit,
) {
    val allowedPackages = allowedApps.map { it.packageName }.toSet()
    val available = launchableApps.filterNot { it.packageName in allowedPackages }
    Text(text = stringResource(R.string.add_apps_title), style = MaterialTheme.typography.titleLarge)
    if (allowedApps.size >= SetupValidator.MAX_ALLOWED_APPS) {
        Text(text = stringResource(R.string.max_apps_reached), style = MaterialTheme.typography.bodyMedium)
    }
    available.forEach { app ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { onAdd(app) },
                enabled = allowedApps.size < SetupValidator.MAX_ALLOWED_APPS,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            ) {
                Text(text = stringResource(R.string.add_app))
            }
        }
    }
}

@Composable
private fun RemoveAppDialog(
    app: AllowedApp,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.remove_app_title, app.label)) },
        text = { Text(text = stringResource(R.string.remove_app_body)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.emergency, contentColor = Color.White),
            ) {
                Text(text = stringResource(R.string.remove_app))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                        .focusRequester(cancelFocus),
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = SimplePhoneColors.emergency,
        )
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.dismiss))
        }
    }
}
