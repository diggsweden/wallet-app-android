// SPDX-FileCopyrightText: 2025 Digg - Agency for Digital Government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import se.digg.wallet.core.designsystem.R
import se.digg.wallet.core.designsystem.theme.WalletTokens
import se.digg.wallet.core.designsystem.theme.walletColors
import se.digg.wallet.core.designsystem.utils.PreviewsWallet
import se.digg.wallet.core.designsystem.utils.WalletPreview

@Composable
fun PidCard(issueDate: Date, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.walletColors.credential
    Card(
        shape = RoundedCornerShape(WalletTokens.Components.Credential.radius),
        onClick = {
            onClick.invoke()
        },
        colors = CardDefaults.cardColors(
            containerColor = colors.background,
            contentColor = colors.foreground,
        ),
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(WalletTokens.Spacing.xl),
            modifier = Modifier.padding(WalletTokens.Components.Credential.padding),
        ) {
            Image(
                painter = painterResource(R.drawable.id_card_24px),
                contentDescription = null,
                modifier = Modifier
                    .background(colors.badge, shape = CircleShape)
                    .padding(WalletTokens.Spacing.md)
                    .size(29.dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(color = colors.badgeIcon),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(WalletTokens.Spacing.lg),
            ) {
                val formattedDate = formatDate(issueDate)
                Text(
                    stringResource(R.string.dashboard_main_pid_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    stringResource(R.string.dashboard_main_pid_description, formattedDate),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

private fun formatDate(date: Date): String {
    val localDateTime = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
    return DateTimeFormatter.ofPattern("dd MMM yyyy").format(localDateTime)
}

@Composable
@PreviewsWallet
private fun Preview() {
    WalletPreview {
        PidCard(
            onClick = {},
            issueDate = Date(),
        )
    }
}
