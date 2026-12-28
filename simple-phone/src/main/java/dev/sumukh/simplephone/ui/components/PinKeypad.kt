package dev.sumukh.simplephone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors

private const val KEY_SIZE_DP = 72
private const val KEY_GAP_DP = 12
private const val MAX_PIN_LENGTH = 6

/** 3x4 PIN keypad with 72dp keys, progress dots and accessible key labels. */
@Composable
fun PinKeypad(
    pinLength: Int,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onOk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KEY_GAP_DP.dp),
    ) {
        PinDots(pinLength = pinLength)
        val rows =
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("⌫", "0", "OK"),
            )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP_DP.dp)) {
                row.forEach { key ->
                    PinKey(
                        key = key,
                        enabled = enabled,
                        onDigit = onDigit,
                        onBackspace = onBackspace,
                        onOk = onOk,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDots(pinLength: Int) {
    val description = stringResource(R.string.pin_digits_entered, pinLength)
    Row(
        horizontalArrangement = Arrangement.spacedBy(KEY_GAP_DP.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        repeat(MAX_PIN_LENGTH) { index ->
            val filled = index < pinLength
            Box(
                modifier =
                    Modifier
                        .size(20.dp)
                        .background(
                            color = if (filled) SimplePhoneColors.primary else Color.Transparent,
                            shape = CircleShape,
                        ).border(2.dp, SimplePhoneColors.outline, CircleShape),
            )
        }
    }
}

@Composable
private fun PinKey(
    key: String,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onOk: () -> Unit,
) {
    val label =
        when (key) {
            "⌫" -> stringResource(R.string.pin_backspace)
            "OK" -> stringResource(R.string.pin_ok)
            else -> key
        }
    val onClick =
        when (key) {
            "⌫" -> onBackspace
            "OK" -> onOk
            else -> ({ onDigit(key.first()) })
        }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .size(KEY_SIZE_DP.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                },
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.surface, contentColor = SimplePhoneColors.onSurface),
    ) {
        Text(
            text = key,
            style = if (key == "OK" || key == "⌫") MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            maxLines = 1,
        )
    }
}
