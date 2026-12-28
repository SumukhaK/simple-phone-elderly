package dev.sumukh.simplephone.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Large contact row with avatar, name, number and a 64dp Call button. */
@Composable
fun ContactButton(
    contact: Contact,
    useDialerFallback: Boolean,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
    val callLabel = if (useDialerFallback) stringResource(R.string.open_dialer) else stringResource(R.string.call)
    val callDescription = stringResource(R.string.call_contact_semantics, contact.name, contact.phoneNumber)
    Card(
        modifier = modifier.fillMaxWidth().heightIn(min = SimplePhoneDimens.primaryActionHeight).testTag("contact_card_${contact.id}"),
        shape = RoundedCornerShape(SimplePhoneDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = SimplePhoneColors.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SimplePhoneDimens.primaryGap),
            verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            ContactHeader(contact = contact)
            Button(
                onClick = onCall,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                        .semantics {
                            role = Role.Button
                            contentDescription = callDescription
                        },
                shape = RoundedCornerShape(SimplePhoneDimens.cardRadius),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.primary, contentColor = Color.White),
            ) {
                Text(
                    text = callLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            if (onRemove != null) {
                OutlinedButton(
                    onClick = onRemove,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                ) {
                    Text(text = stringResource(R.string.remove_contact), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun ContactHeader(contact: Contact) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ContactAvatar(name = contact.name)
        Spacer(Modifier.width(SimplePhoneDimens.primaryGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.titleLarge,
                color = SimplePhoneColors.onSurface,
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = SimplePhoneColors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun ContactAvatar(name: String) {
    val initials =
        name
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }
    Box(
        modifier = Modifier.size(56.dp).background(SimplePhoneColors.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}
