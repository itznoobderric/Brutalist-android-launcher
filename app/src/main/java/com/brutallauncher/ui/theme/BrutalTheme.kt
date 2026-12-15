package com.brutallauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val BrutalColorScheme = lightColorScheme(
    primary = BrutalTokens.AccentYellow,
    onPrimary = BrutalTokens.BorderAndTextColor,
    secondary = BrutalTokens.AccentPink,
    onSecondary = BrutalTokens.BorderAndTextColor,
    tertiary = BrutalTokens.AccentBlue,
    onTertiary = BrutalTokens.BorderAndTextColor,
    background = BrutalTokens.BackgroundColor,
    onBackground = BrutalTokens.BorderAndTextColor,
    surface = BrutalTokens.BackgroundColor,
    onSurface = BrutalTokens.BorderAndTextColor
)

@Composable
fun BrutalLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BrutalColorScheme,
        typography = BrutalTypography,
        content = content
    )
}
