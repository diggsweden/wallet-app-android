// SPDX-FileCopyrightText: 2025 Digg - Agency for Digital Government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val LocalWalletColors = staticCompositionLocalOf<WalletTokens.Colors> {
    error("Wrap content in WalletTheme")
}

val MaterialTheme.walletColors: WalletTokens.Colors
    @Composable
    @ReadOnlyComposable
    get() = LocalWalletColors.current

@Composable
fun isWalletInDarkTheme(): Boolean = MaterialTheme.walletColors === WalletTokens.Colors.dark

private fun WalletTokens.Colors.materialScheme(inverse: WalletTokens.Colors) = ColorScheme(
    primary = actionPrimary,
    onPrimary = textOnAccent,
    primaryContainer = actionSubtle,
    onPrimaryContainer = textPrimary,
    inversePrimary = inverse.actionPrimary,
    secondary = accentTealStrong,
    onSecondary = accentTealOnStrong,
    secondaryContainer = accentTealSurface,
    onSecondaryContainer = accentTealOnSurface,
    tertiary = textSecondary,
    onTertiary = surfaceDefault,
    tertiaryContainer = accentAmberSurface,
    onTertiaryContainer = accentAmberOnSurface,
    background = backgroundPage,
    onBackground = textPrimary,
    surface = surfaceDefault,
    onSurface = textPrimary,
    surfaceVariant = surfaceSubtle,
    onSurfaceVariant = textSecondary,
    surfaceTint = actionPrimary,
    inverseSurface = textPrimary,
    inverseOnSurface = surfaceDefault,
    error = accentGarnetStrong,
    onError = accentGarnetOnStrong,
    errorContainer = statusErrorBackground,
    onErrorContainer = statusErrorForeground,
    outline = borderStrong,
    outlineVariant = borderSubtle,
    scrim = systemCamera,
    surfaceBright = surfaceDefault,
    surfaceDim = surfaceSubtle,
    surfaceContainerLowest = surfaceDefault,
    surfaceContainerLow = surfaceDefault,
    surfaceContainer = surfaceSubtle,
    surfaceContainerHigh = surfaceSubtle,
    surfaceContainerHighest = surfaceSubtle,
    primaryFixed = WalletTokens.Colors.light.actionSubtle,
    primaryFixedDim = WalletTokens.Colors.dark.actionPrimary,
    onPrimaryFixed = brandNavy,
    onPrimaryFixedVariant = brandDecorative,
    secondaryFixed = WalletTokens.Colors.light.accentTealSurface,
    secondaryFixedDim = WalletTokens.Colors.dark.accentTealStrong,
    onSecondaryFixed = WalletTokens.Colors.light.accentTealOnSurface,
    onSecondaryFixedVariant = WalletTokens.Colors.dark.accentTealOnStrong,
    tertiaryFixed = WalletTokens.Colors.light.accentAmberSurface,
    tertiaryFixedDim = WalletTokens.Colors.dark.accentAmberStrong,
    onTertiaryFixed = WalletTokens.Colors.light.accentAmberOnSurface,
    onTertiaryFixedVariant = WalletTokens.Colors.dark.accentAmberOnStrong,
)

private val LightScheme = WalletTokens.Colors.light.materialScheme(WalletTokens.Colors.dark)
private val DarkScheme = WalletTokens.Colors.dark.materialScheme(WalletTokens.Colors.light)

@Composable
fun WalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) WalletTokens.Colors.dark else WalletTokens.Colors.light
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> {
            DarkScheme
        }

        else -> {
            LightScheme
        }
    }

    CompositionLocalProvider(LocalWalletColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = WalletTypography,
            content = content,
        )
    }
}
