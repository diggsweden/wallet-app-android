// SPDX-FileCopyrightText: 2025 Digg - Agency for Digital Government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import se.digg.wallet.core.designsystem.R

private val Inter = FontFamily(
    Font(R.font.inter),
    Font(
        R.font.inter,
        FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        R.font.inter,
        FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

private fun WalletTokens.Typography.style() = TextStyle(
    fontFamily = Inter,
    fontWeight = FontWeight(weight),
    fontSize = size,
    lineHeight = lineHeight,
)

internal val WalletTypography = with(WalletTokens.Typography) {
    Typography(
        displayLarge = display.style(),
        displayMedium = display.style(),
        displaySmall = display.style(),
        headlineLarge = display.style(),
        headlineMedium = heading.style(),
        headlineSmall = subtitle.style(),
        titleLarge = subtitle.style(),
        titleMedium = body.style().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = small.style().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = body.style(),
        bodyMedium = small.style(),
        bodySmall = caption.style(),
        labelLarge = small.style().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = caption.style().copy(fontWeight = FontWeight.SemiBold),
        labelSmall = caption.style(),
    )
}
