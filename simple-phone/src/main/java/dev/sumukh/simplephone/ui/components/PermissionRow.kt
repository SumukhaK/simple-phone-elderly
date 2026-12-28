package dev.sumukh.simplephone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Permission row with icon, text state, explanation and a 64dp Fix/Open button. */
@Composable
fun PermissionRow(
    title: String,
    explanation: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SimplePhoneDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = SimplePhoneColors.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SimplePhoneDimens.primaryGap),
            verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (granted) SimplePhoneColors.checkIn else SimplePhoneColors.degradedText,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.padding(start = SimplePhoneDimens.minGap)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SimplePhoneColors.onSurface,
                    )
                    Text(
                        text = stringResource(if (granted) R.string.permission_granted else R.string.permission_not_granted),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (granted) SimplePhoneColors.checkIn else SimplePhoneColors.degradedText,
                    )
                }
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = SimplePhoneColors.onSurfaceMuted,
            )
            Button(
                onClick = onAction,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                        .then(buttonModifier),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
