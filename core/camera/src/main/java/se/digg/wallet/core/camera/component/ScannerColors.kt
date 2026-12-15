// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.camera.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import se.digg.wallet.core.designsystem.theme.walletColors

internal val scannerOverlayColor: Color
    @Composable get() = MaterialTheme.walletColors.system.camera.copy(alpha = 0.6f)
