package dev.sumukh.simplephone.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.SetupFlow
import dev.sumukh.simplephone.core.SetupStep
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.ui.caregiver.PermissionCheckItem
import dev.sumukh.simplephone.ui.caregiver.permissionExplanation
import dev.sumukh.simplephone.ui.caregiver.permissionTitle
import dev.sumukh.simplephone.ui.components.PermissionRow
import dev.sumukh.simplephone.ui.components.StatusCard
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.util.UUID

@Composable
internal fun SetupTopBar(
    step: SetupStep,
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
            text = stringResource(R.string.setup_progress, SetupFlow.progress(step), SetupFlow.total()),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
internal fun SetupErrorBanner(message: String?) {
    if (message == null) return
    Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = SimplePhoneColors.emergency,
    )
}

@Composable
internal fun SetupNextButton(
    label: String = stringResource(R.string.next),
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.primaryActionHeight),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun WelcomeStep(onNext: () -> Unit) {
    Text(text = stringResource(R.string.setup_welcome_title), style = MaterialTheme.typography.headlineLarge)
    Text(text = stringResource(R.string.setup_welcome_body), style = MaterialTheme.typography.bodyLarge)
    SetupNextButton(onClick = onNext)
}

@Composable
internal fun LanguageStep(
    languageTag: String,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_language_title), style = MaterialTheme.typography.headlineLarge)
    LanguageButton(
        label = stringResource(R.string.language_english),
        selected = languageTag == "en",
        onClick = { onSelect("en") },
    )
    LanguageButton(
        label = stringResource(R.string.language_kannada),
        selected = languageTag == "kn",
        onClick = { onSelect("kn") },
    )
    SetupNextButton(onClick = onNext)
}

@Composable
private fun LanguageButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
internal fun PermissionsStep(
    permissions: List<PermissionCheckItem>,
    onFix: (AppPermission) -> Unit,
    onRequestRuntime: (AppPermission) -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_permissions_title), style = MaterialTheme.typography.headlineLarge)
    permissions.forEach { item ->
        PermissionRow(
            title = permissionTitle(item.permission),
            explanation = permissionExplanation(item.permission),
            granted = item.granted,
            actionLabel = stringResource(if (item.granted) R.string.permission_open else R.string.permission_allow),
            onAction = {
                if (item.permission.isRuntimePermission()) {
                    onRequestRuntime(item.permission)
                } else {
                    onFix(item.permission)
                }
            },
        )
    }
    SetupNextButton(onClick = onNext)
}

@Composable
internal fun ContactsStep(
    contacts: List<Contact>,
    onAdd: (Contact) -> Unit,
    onRemove: (String) -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_contacts_title), style = MaterialTheme.typography.headlineLarge)
    Text(text = stringResource(R.string.setup_contacts_body), style = MaterialTheme.typography.bodyMedium)
    contacts.forEach { contact ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Text(
                text = if (contact.isEmergency) "${contact.name} (${stringResource(R.string.emergency_contact)})" else contact.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { onRemove(contact.id) },
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            ) {
                Text(text = stringResource(R.string.remove_contact))
            }
        }
    }
    AddSetupContactForm(onAdd = onAdd)
    SetupNextButton(onClick = onNext)
}

@Composable
private fun AddSetupContactForm(onAdd: (Contact) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var emergency by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(text = stringResource(R.string.contact_name)) },
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text(text = stringResource(R.string.contact_phone)) },
        modifier = Modifier.fillMaxWidth(),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = emergency, onCheckedChange = { emergency = it })
        Text(text = stringResource(R.string.emergency_contact), style = MaterialTheme.typography.bodyMedium)
    }
    OutlinedButton(
        onClick = {
            onAdd(
                Contact(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    phoneNumber = phone.trim(),
                    isEmergency = emergency,
                    priority = if (emergency) 0 else 1,
                ),
            )
            name = ""
            phone = ""
            emergency = false
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
    ) {
        Text(text = stringResource(R.string.add_contact), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun AppsStep(
    allowedApps: List<AllowedApp>,
    launchableApps: List<AllowedApp>,
    onAdd: (AllowedApp) -> Unit,
    onRemove: (String) -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_apps_title), style = MaterialTheme.typography.headlineLarge)
    Text(text = stringResource(R.string.setup_apps_body), style = MaterialTheme.typography.bodyMedium)
    allowedApps.forEach { app ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Text(text = app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = { onRemove(app.packageName) },
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            ) {
                Text(text = stringResource(R.string.remove_app))
            }
        }
    }
    val allowedPackages = allowedApps.map { it.packageName }.toSet()
    val available = launchableApps.filterNot { it.packageName in allowedPackages }
    if (allowedApps.size >= SetupValidator.MAX_ALLOWED_APPS) {
        Text(text = stringResource(R.string.max_apps_reached), style = MaterialTheme.typography.bodyMedium)
    }
    available.forEach { app ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Text(text = app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Button(
                onClick = { onAdd(app) },
                enabled = allowedApps.size < SetupValidator.MAX_ALLOWED_APPS,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            ) {
                Text(text = stringResource(R.string.add_app))
            }
        }
    }
    SetupNextButton(onClick = onNext)
}

@Composable
internal fun PinStep(
    pin: String,
    pinConfirm: String,
    onPin: (String) -> Unit,
    onPinConfirm: (String) -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_pin_title), style = MaterialTheme.typography.headlineLarge)
    Text(text = stringResource(R.string.setup_pin_body), style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
        value = pin,
        onValueChange = onPin,
        label = { Text(text = stringResource(R.string.setup_pin_label)) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = pinConfirm,
        onValueChange = onPinConfirm,
        label = { Text(text = stringResource(R.string.setup_pin_confirm_label)) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )
    SetupNextButton(onClick = onNext)
}

@Composable
internal fun CheckInStep(
    emergencyNumber: String,
    observerUrl: String,
    onEmergencyNumber: (String) -> Unit,
    onObserverUrl: (String) -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_check_in_title), style = MaterialTheme.typography.headlineLarge)
    OutlinedTextField(
        value = emergencyNumber,
        onValueChange = onEmergencyNumber,
        label = { Text(text = stringResource(R.string.emergency_number_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = observerUrl,
        onValueChange = onObserverUrl,
        label = { Text(text = stringResource(R.string.setup_observer_url_label)) },
        modifier = Modifier.fillMaxWidth(),
    )
    SetupNextButton(onClick = onNext)
}

@Composable
internal fun VerifyStep(
    health: HomeUiState,
    isDefaultHome: Boolean,
    degradedAcknowledged: Boolean,
    onAcknowledge: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRefresh: () -> Unit,
    onNext: () -> Unit,
) {
    Text(text = stringResource(R.string.setup_verify_title), style = MaterialTheme.typography.headlineLarge)
    StatusCard(
        state = health.state,
        copy = health.statusCopy,
        lastCheckInAt = health.lastCheckInAt,
        onAction = onRefresh,
    )
    if (health.reasons.isNotEmpty()) {
        health.reasons.forEachIndexed { index, reason ->
            Text(text = "${index + 1}. ${reason.caregiverText}", style = MaterialTheme.typography.bodyLarge)
        }
    }
    PermissionRow(
        title = stringResource(R.string.setup_default_home_title),
        explanation = stringResource(R.string.setup_default_home_explanation),
        granted = isDefaultHome,
        actionLabel = stringResource(if (isDefaultHome) R.string.permission_open else R.string.setup_set_default_home),
        onAction = onRequestDefaultHome,
    )
    if (health.state != dev.sumukh.simplephone.core.ProtectionState.PROTECTED) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = degradedAcknowledged, onCheckedChange = { onAcknowledge() })
            Text(text = stringResource(R.string.setup_acknowledge_degraded), style = MaterialTheme.typography.bodyMedium)
        }
    }
    SetupNextButton(label = stringResource(R.string.setup_finish), onClick = onNext)
}

@Composable
internal fun DoneStep(onDone: () -> Unit) {
    Text(text = stringResource(R.string.setup_done_title), style = MaterialTheme.typography.headlineLarge)
    Text(text = stringResource(R.string.setup_done_body), style = MaterialTheme.typography.bodyLarge)
    SetupNextButton(label = stringResource(R.string.setup_go_home), onClick = onDone)
}

@Composable
internal fun ExitSetupDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.setup_exit_title)) },
        text = { Text(text = stringResource(R.string.setup_exit_body)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.emergency, contentColor = Color.White),
            ) {
                Text(text = stringResource(R.string.setup_exit_confirm))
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

internal fun AppPermission.isRuntimePermission(): Boolean =
    this == AppPermission.NOTIFICATIONS ||
        this == AppPermission.CALL_PHONE ||
        this == AppPermission.SEND_SMS ||
        this == AppPermission.CONTACTS ||
        this == AppPermission.LOCATION
