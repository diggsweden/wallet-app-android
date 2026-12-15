// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import se.digg.wallet.core.designsystem.R
import se.digg.wallet.core.designsystem.theme.WalletTokens
import se.digg.wallet.core.designsystem.theme.walletColors
import se.digg.wallet.core.designsystem.utils.PreviewsWallet
import se.digg.wallet.core.designsystem.utils.WalletPreview

@Composable
fun OutLinedInput(
    value: String,
    labelText: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hintText: String? = null,
    errorText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    cornerRadius: Dp = WalletTokens.Radius.md,
    keyboardOptions: KeyboardOptions? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Text(text = labelText, style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth(),
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = hintText ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            shape = RoundedCornerShape(cornerRadius),
            textStyle = MaterialTheme.typography.bodyLarge,
            isError = isError,
            singleLine = singleLine,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.walletColors.focusRing,
                errorContainerColor = MaterialTheme.colorScheme.errorContainer,
                errorTextColor = MaterialTheme.colorScheme.onErrorContainer,
                errorPlaceholderColor = MaterialTheme.colorScheme.onErrorContainer,
                errorCursorColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            keyboardOptions = keyboardOptions ?: KeyboardOptions.Default,
        )
        if (isError) {
            Spacer(modifier = Modifier.height(height = 6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.error_outline),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Spacer(modifier = Modifier.width(width = 6.dp))
                Text(
                    text = errorText ?: "Error",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
@PreviewsWallet
private fun Preview() {
    WalletPreview {
        Column {
            OutLinedInput(
                value = "",
                labelText = "Label text goes here",
                onValueChange = {},
                hintText = "Hint text goes here",
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutLinedInput(
                value = "Agagag",
                labelText = "Label text goes here",
                onValueChange = {},
                hintText = "Hint text goes here",
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutLinedInput(
                value = "Halloj",
                labelText = "Label text goes here",
                onValueChange = {},
                hintText = "Hint text goes here",
                errorText = @Suppress("ktlint:standard:max-line-length")
                "Error error error asd aopsdi iojsdoi joiajsdo ijaosidj oij adosijaoisdj oijas doija",
                isError = true,
            )
        }
    }
}
