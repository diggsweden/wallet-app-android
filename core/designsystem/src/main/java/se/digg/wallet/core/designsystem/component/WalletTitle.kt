// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import se.digg.wallet.core.designsystem.R
import se.digg.wallet.core.designsystem.theme.WalletTokens
import se.digg.wallet.core.designsystem.theme.walletColors

@Composable
fun WalletTitle(modifier: Modifier = Modifier) {
    Column(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_intro_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.walletColors.dashboard.title,
        )
        Spacer(modifier = Modifier.height(WalletTokens.Spacing.md))
        Text(
            stringResource(R.string.onboarding_intro_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.walletColors.dashboard.body,
        )
    }
}
