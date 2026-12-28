package dev.sumukh.simplephone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

/** Large app tile with a 48dp icon placeholder, label and "Open <app>" semantics. */
@Composable
fun AppTile(
    app: AllowedApp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
    val description = stringResource(R.string.open_app_semantics, app.label)
    Card(
        modifier = modifier.heightIn(min = 96.dp).widthIn(min = 140.dp),
        shape = RoundedCornerShape(SimplePhoneDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = SimplePhoneColors.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SimplePhoneDimens.minGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.minGap),
        ) {
            Button(
                onClick = onClick,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = description
                        },
                shape = RoundedCornerShape(SimplePhoneDimens.cardRadius),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.apps, contentColor = Color.White),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = app.label.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (onRemove != null) {
                OutlinedButton(
                    onClick = onRemove,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                ) {
                    Text(text = stringResource(R.string.remove_app), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
