// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import se.digg.wallet.core.designsystem.component.InfoNote
import se.digg.wallet.core.designsystem.theme.WalletTheme
import se.digg.wallet.core.designsystem.theme.WalletTokens
import se.digg.wallet.core.designsystem.theme.isWalletInDarkTheme
import se.digg.wallet.core.designsystem.theme.walletColors

class WalletThemeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun appAppearanceUpdatesMaterialAndWalletColorsTogether() {
        val dark = mutableStateOf(false)
        val message = "Only the chosen recipient can read this information."
        compose.setContent {
            val density = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides density) {
                WalletTheme(darkTheme = dark.value) {
                    val expected = if (dark.value) {
                        WalletTokens.Colors.dark
                    } else {
                        WalletTokens.Colors.light
                    }
                    assertEquals(dark.value, isWalletInDarkTheme())
                    assertSame(expected, MaterialTheme.walletColors)
                    assertEquals(expected.actionPrimary, MaterialTheme.colorScheme.primary)
                    assertEquals(expected.textOnAccent, MaterialTheme.colorScheme.onPrimary)
                    assertEquals(expected.backgroundPage, MaterialTheme.colorScheme.background)
                    assertEquals(
                        WalletTokens.Typography.body.size,
                        MaterialTheme.typography.bodyLarge.fontSize,
                    )
                    InfoNote(text = message)
                }
            }
        }
        compose.onNodeWithText(message).assertIsDisplayed()
        compose.runOnIdle { dark.value = true }
        compose.onNodeWithText(message).assertIsDisplayed()
    }
}
