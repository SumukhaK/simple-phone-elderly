package dev.sumukh.simplephone.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import dev.sumukh.simplephone.R
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.ui.components.PrimaryActionButton
import dev.sumukh.simplephone.ui.components.StatusCard
import dev.sumukh.simplephone.ui.navigation.Screen
import dev.sumukh.simplephone.ui.theme.SimplePhoneColors
import dev.sumukh.simplephone.ui.theme.SimplePhoneDimens

private data class HomeAction(
    val label: String,
    val hint: String,
    val icon: ImageVector,
    val color: Color,
    val screen: Screen,
)

/** Home screen with the truthful status card, six large actions and Caregiver entry. */
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    val columns = if (fontScale >= 1.5f) 1 else 2
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SimplePhoneDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
        )
        StatusCard(
            state = uiState.state,
            copy = uiState.statusCopy,
            lastCheckInAt = uiState.lastCheckInAt,
            onAction = {
                when (uiState.state) {
                    ProtectionState.PROTECTED,
                    ProtectionState.DEGRADED,
                    ProtectionState.UNSUPPORTED,
                    -> onNavigate(Screen.HealthDetails)
                    ProtectionState.UNKNOWN -> onIntent(HomeIntent.CheckAgain)
                }
            },
        )
        ActionGrid(actions = homeActions(), columns = columns, onNavigate = onNavigate)
        OutlinedButton(
            onClick = { onNavigate(Screen.Caregiver) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SimplePhoneDimens.secondaryButtonHeight),
        ) {
            Text(text = stringResource(R.string.caregiver), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ActionGrid(
    actions: List<HomeAction>,
    columns: Int,
    onNavigate: (Screen) -> Unit,
) {
    actions.chunked(columns).forEach { rowActions ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SimplePhoneDimens.primaryGap),
        ) {
            rowActions.forEach { action ->
                PrimaryActionButton(
                    label = action.label,
                    hint = action.hint,
                    icon = action.icon,
                    color = action.color,
                    onClick = { onNavigate(action.screen) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (rowActions.size < columns) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun homeActions(): List<HomeAction> =
    listOf(
        HomeAction(
            label = stringResource(R.string.screen_call_family),
            hint = stringResource(R.string.hint_call_family),
            icon = Icons.Default.Phone,
            color = SimplePhoneColors.primary,
            screen = Screen.CallFamily,
        ),
        HomeAction(
            label = stringResource(R.string.screen_messages),
            hint = stringResource(R.string.hint_messages),
            icon = Icons.Default.Email,
            color = SimplePhoneColors.secondary,
            screen = Screen.Messages,
        ),
        HomeAction(
            label = stringResource(R.string.screen_emergency),
            hint = stringResource(R.string.hint_emergency),
            icon = Icons.Default.Warning,
            color = SimplePhoneColors.emergency,
            screen = Screen.Emergency,
        ),
        HomeAction(
            label = stringResource(R.string.screen_sos),
            hint = stringResource(R.string.hint_sos),
            icon = Icons.Default.Notifications,
            color = SimplePhoneColors.sos,
            screen = Screen.Sos,
        ),
        HomeAction(
            label = stringResource(R.string.screen_check_in),
            hint = stringResource(R.string.hint_check_in),
            icon = Icons.Default.CheckCircle,
            color = SimplePhoneColors.checkIn,
            screen = Screen.CheckIn,
        ),
        HomeAction(
            label = stringResource(R.string.screen_apps),
            hint = stringResource(R.string.hint_apps),
            icon = Icons.AutoMirrored.Filled.List,
            color = SimplePhoneColors.apps,
            screen = Screen.Apps,
        ),
    )
