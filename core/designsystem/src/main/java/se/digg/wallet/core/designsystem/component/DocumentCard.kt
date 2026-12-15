// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import se.digg.wallet.core.designsystem.R
import se.digg.wallet.core.designsystem.theme.WalletTokens
import se.digg.wallet.core.designsystem.theme.walletColors
import se.digg.wallet.core.designsystem.utils.PreviewsWallet
import se.digg.wallet.core.designsystem.utils.WalletPreview

@Composable
fun DocumentCard(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.walletColors.wallet
    Card(
        shape = RoundedCornerShape(WalletTokens.Components.Credential.radius),
        onClick = {
            onClick.invoke()
        },
        colors = CardDefaults.cardColors(
            containerColor = colors.categoryAmberBackground,
            contentColor = colors.categoryAmberForeground,
        ),
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(WalletTokens.Components.Credential.padding),
        ) {
            Image(
                painter = painterResource(R.drawable.id_card_24px),
                contentDescription = null,
                modifier = Modifier.size(29.dp),
                colorFilter = ColorFilter.tint(color = colors.categoryAmberForeground),
            )
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
@PreviewsWallet
private fun Preview() {
    WalletPreview {
        DocumentCard(
            title = "Document",
            onClick = {},
        )
    }
}
