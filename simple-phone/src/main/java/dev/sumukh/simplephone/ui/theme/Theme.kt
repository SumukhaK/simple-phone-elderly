package dev.sumukh.simplephone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors =
    lightColorScheme(
        primary = SimplePhoneColors.primary,
        onPrimary = SimplePhoneColors.background,
        secondary = SimplePhoneColors.secondary,
        onSecondary = SimplePhoneColors.background,
        background = SimplePhoneColors.background,
        onBackground = SimplePhoneColors.onSurface,
        surface = SimplePhoneColors.surface,
        onSurface = SimplePhoneColors.onSurface,
        outline = SimplePhoneColors.outline,
        error = SimplePhoneColors.emergency,
        onError = SimplePhoneColors.background,
    )

private val DarkColors =
    darkColorScheme(
        primary = SimplePhoneColors.primary,
        onPrimary = SimplePhoneColors.background,
        secondary = SimplePhoneColors.secondary,
        onSecondary = SimplePhoneColors.background,
        background = SimplePhoneDarkColors.background,
        onBackground = SimplePhoneDarkColors.onSurface,
        surface = SimplePhoneDarkColors.surface,
        onSurface = SimplePhoneDarkColors.onSurface,
        outline = SimplePhoneDarkColors.outline,
        error = SimplePhoneColors.emergency,
        onError = SimplePhoneColors.background,
    )

@Composable
fun SimplePhoneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SimplePhoneTypography,
        content = content,
    )
}
