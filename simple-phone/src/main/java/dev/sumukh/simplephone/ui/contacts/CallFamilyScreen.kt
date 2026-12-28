package dev.sumukh.simplephone.ui.contacts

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.util.UUID

/** Call Family screen with large contact buttons and caregiver add/remove. */
@Composable
fun CallFamilyScreen(
    uiState: ContactsUiState,
    onIntent: (ContactsIntent) -> Unit,
    onBack: () -> Unit,
    caregiverMode: Boolean = false,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        CallFamilyTopBar(onBack = onBack)
        uiState.errorMessage?.let { message ->
            ErrorBanner(message = message, onDismiss = { onIntent(ContactsIntent.DismissError) })
        }
        if (uiState.contacts.isEmpty() && !uiState.loading) {
            Text(
                text = stringResource(R.string.no_contacts),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        uiState.contacts.forEach { contact ->
            val onRemove: (() -> Unit)? =
                if (caregiverMode) {
                    { onIntent(ContactsIntent.RequestRemove(contact)) }
                } else {
                    null
                }
            ContactButton(
                contact = contact,
                useDialerFallback = uiState.useDialerFallback,
                onCall = { onIntent(ContactsIntent.Call(contact)) },
                onRemove = onRemove,
            )
        }
        if (caregiverMode) {
            Button(
                onClick = { showAddDialog = true },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            ) {
                Text(text = stringResource(R.string.add_contact), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { contact ->
                showAddDialog = false
                onIntent(ContactsIntent.Add(contact))
            },
        )
    }
    uiState.pendingRemoval?.let { contact ->
        RemoveContactDialog(
            contact = contact,
            onConfirm = { onIntent(ContactsIntent.ConfirmRemove) },
            onDismiss = { onIntent(ContactsIntent.CancelRemove) },
        )
    }
}

@Composable
private fun CallFamilyTopBar(onBack: () -> Unit) {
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
            text = stringResource(R.string.screen_call_family),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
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

@Composable
private fun RemoveContactDialog(
    contact: Contact,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.remove_contact_title, contact.name)) },
        text = { Text(text = stringResource(R.string.remove_contact_body)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.emergency, contentColor = Color.White),
            ) {
                Text(text = stringResource(R.string.remove_contact))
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
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (Contact) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var isEmergency by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.add_contact)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(R.string.contact_name)) },
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_field"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(text = stringResource(R.string.contact_phone)) },
                    modifier = Modifier.fillMaxWidth().testTag("contact_phone_field"),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isEmergency, onCheckedChange = { isEmergency = it })
                    Text(text = stringResource(R.string.emergency_contact), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        Contact(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            phoneNumber = phone.trim(),
                            isEmergency = isEmergency,
                            priority = if (isEmergency) 0 else 1,
                        ),
                    )
                },
                modifier =
                    Modifier
                        .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                        .testTag("add_contact_confirm"),
            ) {
                Text(text = stringResource(R.string.add_contact))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}
