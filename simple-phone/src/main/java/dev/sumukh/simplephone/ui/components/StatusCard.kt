package dev.sumukh.simplephone.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.StatusCopy
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.text.DateFormat
import java.util.Date

private enum class StatusBorderStyle {
    SOLID,
    DASHED,
    DOTTED,
    DOUBLE,
}

private data class StatusPalette(
    val content: Color,
    val background: Color,
)

/** Truthful status card with icon, label, explanation, border pattern and action. */
@Composable
fun StatusCard(
    state: ProtectionState,
    copy: StatusCopy,
    lastCheckInAt: Long?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = statusPalette(state)
    val icon = statusIcon(state)
    val borderStyle = statusBorderStyle(state)
    val actionLabel = statusActionLabel(state)
    val lastCheckInText = lastCheckInAt?.let { formatTime(it) }
    val description =
        buildString {
            append(copy.parentLabel)
            append(". ")
            append(copy.parentExplanation.trimEnd('.'))
            append('.')
            if (lastCheckInText != null) {
                append(" Last check-in: ")
                append(lastCheckInText)
                append('.')
            }
        }
    val semanticsModifier =
        Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            contentDescription = description
        }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SimplePhoneDimens.cardRadius))
                .background(palette.background)
                .statusBorder(palette.content, borderStyle, SimplePhoneDimens.cardRadius, SimplePhoneDimens.borderWidth)
                .then(semanticsModifier)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.content,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = copy.parentLabel,
                style = MaterialTheme.typography.titleLarge,
                color = palette.content,
            )
        }
        Text(
            text = copy.parentExplanation,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.content,
        )
        if (lastCheckInText != null) {
            Text(
                text = stringResource(R.string.last_check_in, lastCheckInText),
                style = MaterialTheme.typography.bodySmall,
                color = palette.content,
            )
        }
        Button(
            onClick = onAction,
            modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
            shape = RoundedCornerShape(SimplePhoneDimens.dialogRadius),
            colors = ButtonDefaults.buttonColors(containerColor = palette.content, contentColor = Color.White),
            border = BorderStroke(SimplePhoneDimens.borderWidth, palette.content),
        ) {
            Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun statusPalette(state: ProtectionState): StatusPalette =
    when (state) {
        ProtectionState.PROTECTED -> StatusPalette(SimplePhoneColors.protectedText, SimplePhoneColors.protectedBg)
        ProtectionState.DEGRADED -> StatusPalette(SimplePhoneColors.degradedText, SimplePhoneColors.degradedBg)
        ProtectionState.UNKNOWN -> StatusPalette(SimplePhoneColors.unknownText, SimplePhoneColors.unknownBg)
        ProtectionState.UNSUPPORTED -> StatusPalette(SimplePhoneColors.unsupportedText, SimplePhoneColors.unsupportedBg)
    }

private fun statusIcon(state: ProtectionState): ImageVector =
    when (state) {
        ProtectionState.PROTECTED -> Icons.Default.CheckCircle
        ProtectionState.DEGRADED -> Icons.Default.Warning
        ProtectionState.UNKNOWN -> Icons.Default.Info
        ProtectionState.UNSUPPORTED -> Icons.Default.Clear
    }

private fun statusBorderStyle(state: ProtectionState): StatusBorderStyle =
    when (state) {
        ProtectionState.PROTECTED -> StatusBorderStyle.SOLID
        ProtectionState.DEGRADED -> StatusBorderStyle.DASHED
        ProtectionState.UNKNOWN -> StatusBorderStyle.DOTTED
        ProtectionState.UNSUPPORTED -> StatusBorderStyle.DOUBLE
    }

@Composable
private fun statusActionLabel(state: ProtectionState): String =
    when (state) {
        ProtectionState.PROTECTED -> stringResource(R.string.status_view_details)
        ProtectionState.DEGRADED -> stringResource(R.string.status_fix)
        ProtectionState.UNKNOWN -> stringResource(R.string.status_check_again)
        ProtectionState.UNSUPPORTED -> stringResource(R.string.status_learn_more)
    }

private fun Modifier.statusBorder(
    color: Color,
    style: StatusBorderStyle,
    radius: Dp,
    width: Dp,
): Modifier =
    drawBehind {
        val strokeWidth = width.toPx()
        val corner = CornerRadius(radius.toPx(), radius.toPx())
        val inset = strokeWidth / 2f
        val outer =
            Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(Offset(inset, inset), Size(size.width - strokeWidth, size.height - strokeWidth)),
                        cornerRadius = corner,
                    ),
                )
            }
        val pathEffect =
            when (style) {
                StatusBorderStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
                StatusBorderStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(4f, 8f), 0f)
                StatusBorderStyle.SOLID, StatusBorderStyle.DOUBLE -> null
            }
        drawPath(outer, color, style = Stroke(width = strokeWidth, pathEffect = pathEffect))
        if (style == StatusBorderStyle.DOUBLE) {
            val innerInset = strokeWidth * 2.5f
            val inner =
                Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect =
                                Rect(
                                    Offset(innerInset, innerInset),
                                    Size(size.width - innerInset * 2, size.height - innerInset * 2),
                                ),
                            cornerRadius = corner,
                        ),
                    )
                }
            drawPath(inner, color, style = Stroke(width = strokeWidth))
        }
    }

private fun formatTime(epochMs: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))
