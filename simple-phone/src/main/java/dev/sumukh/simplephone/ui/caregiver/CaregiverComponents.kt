package dev.sumukh.simplephone.ui.caregiver

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.ui.components.PermissionRow
import dev.sumukh.simplephone.ui.components.StatusCard
import dev.sumukh.simplephone.ui.home.HomeUiState
import dev.sumukh.simplephone.ui.navigation.Screen
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens
import java.text.DateFormat
import java.util.Date

@Composable
internal fun CaregiverTopBar(onBack: () -> Unit) {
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
            text = stringResource(R.string.screen_caregiver),
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}

@Composable
internal fun CaregiverHealthSection(
    health: HomeUiState,
    onRefresh: () -> Unit,
) {
    StatusCard(
        state = health.state,
        copy = health.statusCopy,
        lastCheckInAt = health.lastCheckInAt,
        onAction = onRefresh,
    )
    if (health.reasons.isNotEmpty()) {
        Text(text = stringResource(R.string.what_is_wrong), style = MaterialTheme.typography.titleLarge)
        health.reasons.forEachIndexed { index, reason ->
            Text(
                text = "${index + 1}. ${reason.caregiverText}",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
    health.lastCheckInAt?.let { last ->
        Text(
            text = stringResource(R.string.last_check_in, formatTime(last)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    health.nextExpectedAt?.let { next ->
        Text(
            text = stringResource(R.string.next_expected, formatTime(next)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Text(
        text =
            stringResource(
                if (health.foregroundServiceRunning) R.string.fgs_running else R.string.fgs_not_running,
            ),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
internal fun CaregiverPermissionList(
    permissions: List<PermissionCheckItem>,
    onFix: (AppPermission) -> Unit,
) {
    Text(text = stringResource(R.string.permissions_title), style = MaterialTheme.typography.titleLarge)
    permissions.forEach { item ->
        PermissionRow(
            title = permissionTitle(item.permission),
            explanation = permissionExplanation(item.permission),
            granted = item.granted,
            actionLabel = stringResource(if (item.granted) R.string.permission_open else R.string.permission_fix),
            onAction = { onFix(item.permission) },
            buttonModifier = Modifier.testTag("permission_action_${item.permission.name}"),
        )
    }
}

@Composable
internal fun CaregiverActionsSection(
    stopCompleted: Boolean,
    onNavigate: (Screen) -> Unit,
    onRequestStop: () -> Unit,
) {
    CaregiverNavButton(
        label = stringResource(R.string.screen_caregiver_contacts),
        onClick = { onNavigate(Screen.CaregiverContacts) },
    )
    CaregiverNavButton(
        label = stringResource(R.string.screen_caregiver_apps),
        onClick = { onNavigate(Screen.CaregiverApps) },
    )
    CaregiverNavButton(
        label = stringResource(R.string.screen_caregiver_alerts),
        onClick = { onNavigate(Screen.CaregiverAlerts) },
    )
    CaregiverNavButton(
        label = stringResource(R.string.test_alert),
        onClick = { onNavigate(Screen.CaregiverAlerts) },
    )
    CaregiverNavButton(
        label = stringResource(R.string.screen_caregiver_test_sos),
        onClick = { onNavigate(Screen.CaregiverTestSos) },
    )
    CaregiverNavButton(
        label = stringResource(R.string.screen_setup),
        onClick = { onNavigate(Screen.Setup) },
    )
    OutlinedButton(
        onClick = onRequestStop,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
    ) {
        Text(text = stringResource(R.string.screen_stop_check_in), style = MaterialTheme.typography.bodyLarge)
    }
    if (stopCompleted) {
        Text(
            text = stringResource(R.string.check_in_stopped),
            style = MaterialTheme.typography.bodyMedium,
            color = SimplePhoneColors.checkIn,
        )
    }
}

@Composable
private fun CaregiverNavButton(
    label: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SimplePhoneDimens.secondaryButtonHeight)
                .testTag("caregiver_nav_$label"),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun StopCheckInDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.stop_check_in_title)) },
        text = { Text(text = stringResource(R.string.stop_check_in_body)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = SimplePhoneColors.emergency, contentColor = Color.White),
            ) {
                Text(text = stringResource(R.string.screen_stop_check_in))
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
internal fun permissionTitle(permission: AppPermission): String =
    when (permission) {
        AppPermission.NOTIFICATIONS -> stringResource(R.string.permission_notifications)
        AppPermission.EXACT_ALARM -> stringResource(R.string.permission_exact_alarm)
        AppPermission.BATTERY_OPTIMIZATION -> stringResource(R.string.permission_battery)
        AppPermission.CALL_PHONE -> stringResource(R.string.permission_call_phone)
        AppPermission.SEND_SMS -> stringResource(R.string.permission_send_sms)
        AppPermission.CONTACTS -> stringResource(R.string.permission_contacts)
        AppPermission.LOCATION -> stringResource(R.string.permission_location)
    }

@Composable
internal fun permissionExplanation(permission: AppPermission): String =
    when (permission) {
        AppPermission.NOTIFICATIONS -> stringResource(R.string.permission_notifications_explanation)
        AppPermission.EXACT_ALARM -> stringResource(R.string.permission_exact_alarm_explanation)
        AppPermission.BATTERY_OPTIMIZATION -> stringResource(R.string.permission_battery_explanation)
        AppPermission.CALL_PHONE -> stringResource(R.string.permission_call_phone_explanation)
        AppPermission.SEND_SMS -> stringResource(R.string.permission_send_sms_explanation)
        AppPermission.CONTACTS -> stringResource(R.string.permission_contacts_explanation)
        AppPermission.LOCATION -> stringResource(R.string.permission_location_explanation)
    }

private fun formatTime(epochMs: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))
