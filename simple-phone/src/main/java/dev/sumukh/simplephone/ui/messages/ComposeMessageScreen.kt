package dev.sumukh.simplephone.ui.messages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Large compose screen with recipient picker, message field and Send/Cancel. */
@Composable
fun ComposeMessageScreen(
    uiState: MessagesUiState,
    onIntent: (MessagesIntent) -> Unit,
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
        MessagesTopBar(titleRes = R.string.new_message, onBack = onBack)
        SendOutcomeBanner(outcome = uiState.sendOutcome, onDismiss = { onIntent(MessagesIntent.ClearOutcome) })
        Text(text = stringResource(R.string.to_label), style = MaterialTheme.typography.titleLarge)
        if (uiState.contacts.isEmpty()) {
            Text(text = stringResource(R.string.no_contacts), style = MaterialTheme.typography.bodyLarge)
        }
        RecipientPicker(
            contacts = uiState.contacts,
            selectedContact = uiState.selectedContact,
            onSelect = { contact -> onIntent(MessagesIntent.SelectRecipient(contact)) },
        )
        OutlinedTextField(
            value = uiState.draft,
            onValueChange = { text -> onIntent(MessagesIntent.UpdateDraft(text)) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .testTag("message_draft_field"),
            placeholder = {
                Text(
                    text = stringResource(R.string.type_message_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge,
        )
        if (uiState.useComposeFallback) {
            Text(
                text = stringResource(R.string.sms_fallback_note),
                style = MaterialTheme.typography.bodyMedium,
                color = SimplePhoneColors.onSurfaceMuted,
            )
        }
        Button(
            onClick = { onIntent(MessagesIntent.Send) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
        ) {
            Text(
                text = stringResource(if (uiState.useComposeFallback) R.string.open_messaging_app else R.string.send),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        OutlinedButton(
            onClick = onBack,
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
private fun RecipientPicker(
    contacts: List<Contact>,
    selectedContact: Contact?,
    onSelect: (Contact) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap)) {
        contacts.forEach { contact ->
            val isSelected = selectedContact?.id == contact.id
            val description = stringResource(R.string.send_to_semantics, contact.name)
            val modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = description
                    }
            if (isSelected) {
                Button(onClick = { onSelect(contact) }, modifier = modifier) {
                    Text(text = contact.name, style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                OutlinedButton(onClick = { onSelect(contact) }, modifier = modifier) {
                    Text(text = contact.name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
