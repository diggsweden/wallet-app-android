// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.sentry.SentryLogEvent

object SentryLogFilter {
    private val allowedAttributes = setOf(
        "sentry.sdk.name",
        "sentry.sdk.version",
        "sentry.environment",
        "sentry.release",
        "os.name",
        "os.version",
        "device.brand",
        "device.family",
        "device.model",
        "user.id",
    )

    fun filter(log: SentryLogEvent): SentryLogEvent? {
        if (log.attributes?.containsKey("sentry.message.template") == true) {
            return null
        }
        log.attributes = log.attributes?.filterKeys { it in allowedAttributes }
        return log
    }
}
