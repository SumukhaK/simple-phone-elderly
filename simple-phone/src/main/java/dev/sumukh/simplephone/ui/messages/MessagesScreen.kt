package dev.sumukh.simplephone.ui.messages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.text.DateFormat
import java.util.Date

/** Recent conversations from locally sent messages, plus a New message action. */
@Composable
fun MessagesScreen(
    uiState: MessagesUiState,
    onBack: () -> Unit,
    onNewMessage: () -> Unit,
    onOpenConversation: (Contact) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        MessagesTopBar(titleRes = R.string.screen_messages, onBack = onBack)
        if (uiState.useComposeFallback) {
            Text(
                text = stringResource(R.string.sms_fallback_note),
                style = MaterialTheme.typography.bodyMedium,
                color = SimplePhoneColors.onSurfaceMuted,
            )
        }
        if (uiState.conversations.isEmpty() && !uiState.loading) {
            Text(
                text = stringResource(R.string.no_messages),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        uiState.conversations.forEach { conversation ->
            ConversationCard(
                conversation = conversation,
                onClick = { onOpenConversation(conversation.contact) },
            )
        }
        Button(
            onClick = onNewMessage,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.primaryActionHeight),
        ) {
            Text(text = stringResource(R.string.new_message), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ConversationCard(
    conversation: ConversationSummary,
    onClick: () -> Unit,
) {
    val description =
        stringResource(
            R.string.conversation_semantics,
            conversation.contact.name,
            conversation.lastMessage.body,
        )
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.primaryActionHeight)
                .clickable(onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = description
                },
        shape = RoundedCornerShape(SimplePhoneDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = SimplePhoneColors.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SimplePhoneDimens.primaryGap),
            verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Text(
                text = conversation.contact.name,
                style = MaterialTheme.typography.titleLarge,
                color = SimplePhoneColors.onSurface,
            )
            Text(
                text = conversation.lastMessage.body,
                style = MaterialTheme.typography.bodyMedium,
                color = SimplePhoneColors.onSurfaceMuted,
            )
            Text(
                text = formatTime(conversation.lastMessage.at),
                style = MaterialTheme.typography.bodySmall,
                color = SimplePhoneColors.onSurfaceMuted,
            )
        }
    }
}

private fun formatTime(epochMs: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))
