// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.sentry.SentryAttributeType
import io.sentry.SentryLogEvent
import io.sentry.SentryLogEventAttributeValue
import io.sentry.SentryLogLevel
import io.sentry.protocol.SentryId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SentryLogFilterTest {

    private fun log(vararg attributes: Pair<String, String>) =
        SentryLogEvent(SentryId(), 0.0, "Wallet created", SentryLogLevel.INFO).apply {
            this.attributes = attributes.associate { (key, value) ->
                key to SentryLogEventAttributeValue(SentryAttributeType.STRING, value)
            }
        }

    @Test
    fun `a log that used a template is dropped`() {
        val log = log(
            "sentry.message.template" to "Issued %s",
            "sentry.message.parameter.0" to "PID",
        )

        assertNull(SentryLogFilter.filter(log))
    }

    @Test
    fun `only allowlisted attributes are kept`() {
        val log = log(
            "sentry.sdk.name" to "sentry.java.android",
            "sentry.release" to "se.digg.wallet@1.0+1",
            "os.name" to "Android",
            "device.model" to "Pixel 8",
            "user.id" to "installation-id",
            "server.address" to "pixel",
            "sentry.origin" to "manual",
            "issuer" to "https://issuer.example",
        )

        val filtered = SentryLogFilter.filter(log)

        assertEquals(
            setOf("sentry.sdk.name", "sentry.release", "os.name", "device.model", "user.id"),
            filtered?.attributes?.keys,
        )
        assertEquals("Wallet created", filtered?.body)
    }
}
