// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import se.digg.wallet.core.common.extensions.openAppSettings
import se.digg.wallet.core.common.utils.getDeviceInfo
import se.digg.wallet.core.designsystem.component.CollapsingTitleScaffold
import se.digg.wallet.core.designsystem.component.PrimaryButton
import se.digg.wallet.core.designsystem.component.WalletListItem
import se.digg.wallet.core.designsystem.utils.PreviewsWallet
import se.digg.wallet.core.designsystem.utils.WalletPreview

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onAbout: () -> Unit,
    onLanguage: () -> Unit,
    onTheme: () -> Unit,
    onHelp: () -> Unit,
    isFromIntro: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnLogout by rememberUpdatedState(onLogout)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsUiEvent.LocalStorageCleared -> {
                    currentOnLogout()
                }
            }
        }
    }

    SettingsScreen(
        onBackClick = onBack,
        onLogoutClick = viewModel::onLogout,
        onDismissLogoutError = viewModel::onDismissLogoutError,
        onFeedbackClick = { openFeedbackEmail(context) },
        onAppInfoClick = { context.openAppSettings() },
        onHelpClick = onHelp,
        onAboutClick = onAbout,
        onLanguageClick = onLanguage,
        onThemeClick = onTheme,
        uiState = uiState,
        isFromIntro = isFromIntro,
    )
}

private const val FEEDBACK_EMAIL_ADDRESS = "digitalwallet@digg.se"

private fun openFeedbackEmail(context: Context) {
    val deviceInfo = getDeviceInfo(context)
    val body = context.getString(
        R.string.settings_feedback_email_body,
        deviceInfo.appVersionName,
        deviceInfo.appVersionCode,
        deviceInfo.brand,
        deviceInfo.model,
        deviceInfo.osVersion,
        deviceInfo.sdkVersion,
        deviceInfo.networkType.name,
    )
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:".toUri()
        putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL_ADDRESS))
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.settings_feedback_email_subject))
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No email app installed; nothing to fall back to.
    }
}

@Composable
internal fun SettingsScreen(
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onAppInfoClick: () -> Unit,
    onHelpClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onThemeClick: () -> Unit,
    modifier: Modifier = Modifier,
    uiState: SettingsUiState = SettingsUiState(),
    onDismissLogoutError: () -> Unit = {},
    isFromIntro: Boolean = false,
) {
    BackHandler(enabled = uiState.isLoggingOut) {}

    CollapsingTitleScaffold(
        title = stringResource(R.string.settings_title),
        onBackClick = {
            if (!uiState.isLoggingOut) {
                onBackClick()
            }
        },
        modifier = modifier,
    ) {
        SettingsMenu(
            onFeedbackClick = onFeedbackClick,
            onAppInfoClick = onAppInfoClick,
            onHelpClick = onHelpClick,
            onAboutClick = onAboutClick,
            onLanguageClick = onLanguageClick,
            onThemeClick = onThemeClick,
        )
        if (!isFromIntro) {
            SettingsContent(
                isLoggingOut = uiState.isLoggingOut,
                logoutFailed = uiState.logoutFailed,
                onLogoutClick = onLogoutClick,
                onDismissLogoutError = onDismissLogoutError,
            )
        }
    }
}

@Composable
private fun SettingsMenu(
    onFeedbackClick: () -> Unit,
    onAppInfoClick: () -> Unit,
    onHelpClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onThemeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        WalletListItem(
            leadingIconRes = se.digg.wallet.core.designsystem.R.drawable.feedback_24px,
            title = stringResource(R.string.settings_feedback_title),
            description = stringResource(R.string.settings_feedback_description),
            onClick = onFeedbackClick,
            trailingIconRes = se.digg.wallet.core.designsystem.R.drawable.mail_24px,
        )
        HorizontalDivider()
        WalletListItem(
            leadingIconRes = se.digg.wallet.core.designsystem.R.drawable.admin_panel_settings_24px,
            title = stringResource(R.string.settings_app_info_title),
            description = stringResource(R.string.settings_app_info_description),
            onClick = onAppInfoClick,
        )
        HorizontalDivider()
        SettingsRows(
            listOf(
                SettingsRowSpec(
                    iconRes = se.digg.wallet.core.designsystem.R.drawable.language_24px,
                    label = stringResource(R.string.settings_language),
                    onClick = onLanguageClick,
                ),
                SettingsRowSpec(
                    iconRes = se.digg.wallet.core.designsystem.R.drawable.contrast_24px,
                    label = stringResource(R.string.settings_theme),
                    onClick = onThemeClick,
                ),
            ),
        )
        HorizontalDivider()
        SettingsRows(
            listOf(
                SettingsRowSpec(
                    iconRes = se.digg.wallet.core.designsystem.R.drawable.help_24px,
                    label = stringResource(R.string.settings_help),
                    onClick = onHelpClick,
                ),
                SettingsRowSpec(
                    iconRes = se.digg.wallet.core.designsystem.R.drawable.info_24px,
                    label = stringResource(R.string.settings_about),
                    onClick = onAboutClick,
                ),
            ),
        )
    }
}

private data class SettingsRowSpec(
    @DrawableRes val iconRes: Int,
    val label: String,
    val onClick: () -> Unit,
)

@Composable
private fun SettingsRows(items: List<SettingsRowSpec>) {
    items.forEachIndexed { index, item ->
        WalletListItem(leadingIconRes = item.iconRes, title = item.label, onClick = item.onClick)
        if (index != items.lastIndex) {
            HorizontalDivider()
        }
    }
}

@Composable
private fun SettingsContent(
    isLoggingOut: Boolean,
    logoutFailed: Boolean,
    onLogoutClick: () -> Unit,
    onDismissLogoutError: () -> Unit,
) {
    var showSignOutDialog by remember { mutableStateOf(false) }

    PrimaryButton(
        text = stringResource(R.string.settings_logout),
        onClick = { showSignOutDialog = true },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 32.dp, bottom = 32.dp),
        enabled = !isLoggingOut,
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
    )

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(text = stringResource(R.string.settings_logout_dialog_title)) },
            text = { Text(text = stringResource(R.string.settings_logout_dialog_description)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onLogoutClick.invoke()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.settings_logout))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = AlertDialogDefaults.titleContentColor,
                    ),
                ) {
                    Text(text = stringResource(R.string.generic_cancel))
                }
            },
        )
    }

    if (logoutFailed) {
        AlertDialog(
            onDismissRequest = onDismissLogoutError,
            title = { Text(text = stringResource(R.string.generic_error)) },
            text = { Text(text = stringResource(R.string.generic_error_retry)) },
            confirmButton = {
                TextButton(
                    onClick = onLogoutClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.generic_retry))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissLogoutError,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = AlertDialogDefaults.titleContentColor,
                    ),
                ) {
                    Text(text = stringResource(R.string.generic_cancel))
                }
            },
        )
    }
}

@Composable
@PreviewsWallet
private fun SettingsScreenPreview() {
    WalletPreview {
        SettingsScreen(
            onBackClick = {},
            onLogoutClick = {},
            onFeedbackClick = {},
            onAppInfoClick = {},
            onHelpClick = {},
            onAboutClick = {},
            onLanguageClick = {},
            onThemeClick = {},
        )
    }
}
