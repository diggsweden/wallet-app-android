// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.feature.settings

data class SettingsUiState(val isLoggingOut: Boolean = false, val logoutFailed: Boolean = false)

sealed interface SettingsUiEvent {
    data object LocalStorageCleared : SettingsUiEvent
}
