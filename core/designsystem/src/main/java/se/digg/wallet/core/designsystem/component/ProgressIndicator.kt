// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun ProgressIndicator(progress: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier
            .fillMaxWidth()
            .height(11.dp)
            .clip(RoundedCornerShape(8.dp)),
        progress = { progress },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.primaryContainer,
    )
}

@Composable
fun AnimatedLinearProgress(targetProgress: Float, modifier: Modifier = Modifier) {
    val safeTarget = targetProgress.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = safeTarget,
        animationSpec = tween(durationMillis = 400),
        label = "linearProgress",
    )

    ProgressIndicator(progress = animatedProgress, modifier = modifier)
}
