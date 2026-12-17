// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import se.digg.wallet.core.designsystem.R
import se.digg.wallet.core.designsystem.utils.PreviewsWallet
import se.digg.wallet.core.designsystem.utils.WalletPreview

@Composable
fun CredentialOfferHeader(logoUrl: String?, issuerName: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        logoUrl?.let {
            Box(
                modifier =
                    Modifier
                        .wrapContentSize()
                        .heightIn(max = 200.dp, min = 100.dp),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        Text(
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            text = stringResource(R.string.credential_offer_issuer),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            text = issuerName,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@OptIn(ExperimentalCoilApi::class)
@PreviewsWallet
@Composable
private fun CredentialOfferHeaderPreview() {
    WalletPreview {
        val logoColor = MaterialTheme.colorScheme.primary.toArgb()
        CompositionLocalProvider(
            LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler {
                ColorImage(color = logoColor, width = 400, height = 240)
            },
        ) {
            CredentialOfferHeader(
                logoUrl = "https://example.com/logo.png",
                issuerName = "Digg - Agency for Digital Government",
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
