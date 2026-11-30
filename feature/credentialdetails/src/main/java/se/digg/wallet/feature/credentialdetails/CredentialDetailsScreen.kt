// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.feature.credentialdetails

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import se.digg.wallet.core.designsystem.component.CredentialOfferHeader
import se.digg.wallet.core.designsystem.component.GenericErrorScreen
import se.digg.wallet.core.designsystem.component.GenericLoading
import se.digg.wallet.core.designsystem.component.WalletBackButton
import se.digg.wallet.core.designsystem.component.WalletTopAppBar
import se.digg.wallet.core.designsystem.component.claims.ClaimList
import se.digg.wallet.core.designsystem.utils.PreviewsWallet
import se.digg.wallet.core.designsystem.utils.WalletPreview
import se.digg.wallet.core.model.ClaimUiModel
import se.digg.wallet.core.model.ClaimValue

@Composable
fun CredentialDetailsRoute(
    credentialId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CredentialDetailsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(credentialId) { viewModel.loadCredential(credentialId) }

    CredentialDetailsScreen(
        uiState = uiState,
        onBackClick = onBack,
        modifier = modifier,
    )
}

@Composable
internal fun CredentialDetailsScreen(
    uiState: CredentialDetailsState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            WalletTopAppBar(navigationIcon = { WalletBackButton(onClick = onBackClick) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .padding(bottom = 16.dp),
        ) {
            when (uiState) {
                is CredentialDetailsState.Credential -> {
                    uiState.issuer?.let { issuer ->
                        CredentialOfferHeader(
                            logoUrl = uiState.issuerImgUrl.ifEmpty { null },
                            issuerName = issuer,
                            modifier = Modifier.padding(bottom = 30.dp),
                        )
                    }
                    ClaimList(uiState.claims)
                }

                is CredentialDetailsState.Error -> {
                    GenericErrorScreen()
                }

                CredentialDetailsState.Loading -> {
                    GenericLoading()
                }
            }
        }
    }
}

@Composable
@PreviewsWallet
private fun CredentialDetailsScreenSuccessPreview() {
    WalletPreview {
        CredentialDetailsScreen(
            uiState = CredentialDetailsState.Credential(
                claims = listOf(
                    ClaimUiModel(
                        id = "given_name",
                        displayName = "Förnamn",
                        value = ClaimValue.TextValue("Anna"),
                    ),
                    ClaimUiModel(
                        id = "family_name",
                        displayName = "Efternamn",
                        value = ClaimValue.TextValue("Svensson"),
                    ),
                ),
                issuer = "Digg - Agency for Digital Government",
                issuerImgUrl = "",
            ),
            onBackClick = {},
        )
    }
}

@Composable
@PreviewsWallet
private fun CredentialDetailsScreenLoadingPreview() {
    WalletPreview {
        CredentialDetailsScreen(
            uiState = CredentialDetailsState.Loading,
            onBackClick = {},
        )
    }
}

@Composable
@PreviewsWallet
private fun CredentialDetailsScreenErrorPreview() {
    WalletPreview {
        CredentialDetailsScreen(
            uiState = CredentialDetailsState.Error("Failed to load credential"),
            onBackClick = {},
        )
    }
}
