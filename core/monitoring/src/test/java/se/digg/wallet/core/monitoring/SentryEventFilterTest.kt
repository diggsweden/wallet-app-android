// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.sentry.SentryEvent
import io.sentry.SpanContext
import io.sentry.SpanId
import io.sentry.protocol.App
import io.sentry.protocol.Device
import io.sentry.protocol.FeatureFlag
import io.sentry.protocol.FeatureFlags
import io.sentry.protocol.Mechanism
import io.sentry.protocol.Message
import io.sentry.protocol.OperatingSystem
import io.sentry.protocol.Request
import io.sentry.protocol.SentryException
import io.sentry.protocol.SentryId
import io.sentry.protocol.SentrySpan
import io.sentry.protocol.SentryThread
import io.sentry.protocol.SentryTransaction
import io.sentry.protocol.TransactionInfo
import io.sentry.protocol.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SentryEventFilterTest {

    private fun exceptionFor(throwable: Throwable) = SentryException().apply {
        type = throwable.javaClass.simpleName
        module = throwable.javaClass.`package`?.name
        value = throwable.message
    }

    private fun appStartTransaction() = SentryTransaction(
        "App Start",
        0.0,
        1.0,
        listOf(
            SentrySpan(
                0.0,
                1.0,
                SentryId(),
                SpanId(),
                null,
                "activity.load",
                "MainActivity.onCreate",
                null,
                "auto.ui.activity",
                mutableMapOf("screen" to "MainActivity"),
                mutableMapOf(),
                mutableMapOf<String, Any>("thread.name" to "main"),
            ),
        ),
        emptyMap(),
        TransactionInfo("component"),
    ).apply {
        contexts.setTrace(SpanContext("app.start"))
    }

    @Test
    fun `message, extras, modules, server name and request are removed`() {
        val event = SentryEvent().apply {
            message = Message().apply { formatted = "issuer https://issuer.example failed" }
            setExtra("credential", "secret")
            setModules(mapOf("io.sentry" to "8.68.0"))
            serverName = "pixel"
            request = Request().apply { url = "https://issuer.example" }
        }

        val filtered = SentryEventFilter.filter(event)

        assertNull(filtered.message)
        assertNull(filtered.extras)
        assertNull(filtered.getModule("io.sentry"))
        assertNull(filtered.serverName)
        assertNull(filtered.request)
    }

    @Test
    fun `only allowlisted tags are kept`() {
        val event = SentryEvent().apply {
            setTag("gateway.operation", "getClientConfig")
            setTag("gateway.trace_id", "abc")
            setTag("http.status_code", "503")
            setTag("isSideLoaded", "true")
            setTag("issuer", "https://issuer.example")
        }

        val filtered = SentryEventFilter.filter(event)

        assertEquals(
            mapOf(
                "gateway.operation" to "getClientConfig",
                "gateway.trace_id" to "abc",
                "http.status_code" to "503",
            ),
            filtered.tags,
        )
    }

    @Test
    fun `the transaction name is removed from an error event`() {
        val event = SentryEvent().apply { transaction = "MainActivity" }

        assertNull(SentryEventFilter.filter(event).transaction)
    }

    @Test
    fun `the user keeps only the installation id`() {
        val event = SentryEvent().apply {
            user = User().apply {
                id = "installation-id"
                ipAddress = "{{auto}}"
                email = "someone@example.com"
            }
        }

        val user = SentryEventFilter.filter(event).user

        assertEquals("installation-id", user?.id)
        assertNull(user?.ipAddress)
        assertNull(user?.email)
    }

    @Test
    fun `app context keeps only allowlisted keys`() {
        val event = SentryEvent().apply {
            contexts.setApp(
                App().apply {
                    appIdentifier = "se.digg.wallet"
                    appVersion = "1.0"
                    appBuild = "42"
                    buildType = "release"
                    inForeground = true
                    startType = "cold"
                    appName = "Wallet"
                    deviceAppHash = "hash"
                    viewNames = listOf("MainActivity")
                    permissions = mapOf("CAMERA" to "granted")
                },
            )
        }

        val app = SentryEventFilter.filter(event).contexts.app

        assertEquals("se.digg.wallet", app?.appIdentifier)
        assertEquals("1.0", app?.appVersion)
        assertEquals("42", app?.appBuild)
        assertEquals("release", app?.buildType)
        assertEquals(true, app?.inForeground)
        assertEquals("cold", app?.startType)
        assertNull(app?.appName)
        assertNull(app?.deviceAppHash)
        assertNull(app?.viewNames)
        assertNull(app?.permissions)
    }

    @Test
    fun `device context keeps the model, memory and storage but no identifiers or locale`() {
        val event = SentryEvent().apply {
            contexts.setDevice(
                Device().apply {
                    family = "Pixel"
                    manufacturer = "Google"
                    brand = "google"
                    model = "Pixel 8"
                    modelId = "AP2A"
                    archs = arrayOf("arm64-v8a")
                    setSimulator(false)
                    memorySize = 8L
                    freeMemory = 4L
                    setLowMemory(false)
                    storageSize = 128L
                    freeStorage = 64L
                    id = "installation-id"
                    name = "Anna's phone"
                    locale = "sv_SE"
                    timezone = java.util.TimeZone.getTimeZone("Europe/Stockholm")
                    batteryLevel = 50f
                    setCharging(true)
                    connectionType = "wifi"
                    bootTime = java.util.Date()
                },
            )
        }

        val device = SentryEventFilter.filter(event).contexts.device

        assertEquals("Pixel 8", device?.model)
        assertEquals("google", device?.brand)
        assertEquals("AP2A", device?.modelId)
        assertEquals(listOf("arm64-v8a"), device?.archs?.toList())
        assertEquals(8L, device?.memorySize)
        assertEquals(64L, device?.freeStorage)
        assertNull(device?.id)
        assertNull(device?.name)
        assertNull(device?.locale)
        assertNull(device?.timezone)
        assertNull(device?.batteryLevel)
        assertNull(device?.isCharging)
        assertNull(device?.connectionType)
        assertNull(device?.bootTime)
    }

    @Test
    fun `os context keeps name, version, build and rooted`() {
        val event = SentryEvent().apply {
            contexts.setOperatingSystem(
                OperatingSystem().apply {
                    name = "Android"
                    version = "16"
                    build = "BP2A"
                    setRooted(false)
                    kernelVersion = "6.1"
                    rawDescription = "raw"
                },
            )
        }

        val os = SentryEventFilter.filter(event).contexts.operatingSystem

        assertEquals("Android", os?.name)
        assertEquals("16", os?.version)
        assertEquals("BP2A", os?.build)
        assertEquals(false, os?.isRooted)
        assertNull(os?.kernelVersion)
        assertNull(os?.rawDescription)
    }

    @Test
    fun `trace context keeps ids and op but loses description, tags and data`() {
        val trace = SpanContext("app.start").apply {
            description = "MainActivity"
            setTag("screen", "MainActivity")
            setData("app.vitals.start.screen", "MainActivity")
        }
        val event = SentryEvent().apply { contexts.setTrace(trace) }

        val filtered = SentryEventFilter.filter(event).contexts.trace

        assertEquals(trace.traceId, filtered?.traceId)
        assertEquals(trace.spanId, filtered?.spanId)
        assertEquals("app.start", filtered?.operation)
        assertNull(filtered?.description)
        assertTrue(filtered?.tags.orEmpty().isEmpty())
        assertTrue(filtered?.data.orEmpty().isEmpty())
    }

    @Test
    fun `feature flags are kept and every other context is dropped`() {
        val flags = FeatureFlags(listOf(FeatureFlag("new-onboarding", true)))
        val event = SentryEvent().apply {
            contexts.setFeatureFlags(flags)
            contexts.put("culture", mapOf("locale" to "sv_SE", "timezone" to "Europe/Stockholm"))
            contexts.put("os_linux", OperatingSystem().apply { name = "Linux" })
        }

        val contexts = SentryEventFilter.filter(event).contexts

        assertEquals(flags, contexts.featureFlags)
        assertEquals(setOf("flags"), contexts.keys().toList().toSet())
    }

    @Test
    fun `an exception's value becomes its error code`() {
        val error = GatewayRequestFailed(503)
        val event = SentryEvent(error).apply { exceptions = listOf(exceptionFor(error)) }

        val exception = SentryEventFilter.filter(event).exceptions?.single()

        assertEquals("GatewayRequestFailed", exception?.type)
        assertEquals("Code: 503", exception?.value)
    }

    @Test
    fun `an exception without an error code keeps its type but loses its message`() {
        val error = IllegalStateException("could not parse credential for 199001011234")
        val event = SentryEvent(error).apply { exceptions = listOf(exceptionFor(error)) }

        val exception = SentryEventFilter.filter(event).exceptions?.single()

        assertEquals("IllegalStateException", exception?.type)
        assertNull(exception?.value)
    }

    @Test
    fun `a coded cause gets its code while the wrapper loses its message`() {
        val cause = GatewayRequestFailed(502)
        val error = RuntimeException("wrapped: https://issuer.example", cause)
        val event = SentryEvent(error).apply {
            exceptions = listOf(exceptionFor(cause), exceptionFor(error))
        }

        val values = SentryEventFilter.filter(event).exceptions?.map { it.value }

        assertEquals(listOf("Code: 502", null), values)
    }

    @Test
    fun `a native crash keeps its signal number as the code`() {
        val event = SentryEvent().apply {
            exceptions = listOf(
                SentryException().apply {
                    type = "SIGSEGV"
                    value = "Segfault"
                    mechanism = Mechanism().apply {
                        type = "Tombstone"
                        meta = mapOf("number" to 11, "name" to "SIGSEGV")
                    }
                },
            )
        }

        val exception = SentryEventFilter.filter(event).exceptions?.single()

        assertEquals("SIGSEGV", exception?.type)
        assertEquals("Code: 11", exception?.value)
    }

    @Test
    fun `mechanism description, data and help link are removed`() {
        val event = SentryEvent().apply {
            exceptions = listOf(
                SentryException().apply {
                    type = "ApplicationNotResponding"
                    mechanism = Mechanism().apply {
                        type = "ANR"
                        description = "free text"
                        data = mapOf("key" to "value")
                        helpLink = "https://example.com"
                    }
                },
            )
        }

        val mechanism = SentryEventFilter.filter(event).exceptions?.single()?.mechanism

        assertEquals("ANR", mechanism?.type)
        assertNull(mechanism?.description)
        assertNull(mechanism?.data)
        assertNull(mechanism?.helpLink)
    }

    @Test
    fun `thread names that could hold a url are removed`() {
        val event = SentryEvent().apply {
            threads = listOf(
                SentryThread().apply { name = "main" },
                SentryThread().apply { name = "DefaultDispatcher-worker-1" },
                SentryThread().apply { name = "OkHttp https://issuer.example/credential" },
            )
        }

        val names = SentryEventFilter.filter(event).threads?.map { it.name }

        assertEquals(listOf("main", "DefaultDispatcher-worker-1", null), names)
    }

    @Test
    fun `a transaction keeps its name and op but loses span data, tags and other contexts`() {
        val transaction = appStartTransaction().apply {
            setTag("isSideLoaded", "true")
            setExtra("key", "value")
            contexts.setDevice(Device().apply { locale = "sv_SE" })
        }

        val filtered = SentryEventFilter.filter(transaction)

        assertEquals("App Start", filtered.transaction)
        assertEquals("app.start", filtered.contexts.trace?.operation)
        assertTrue(filtered.tags.orEmpty().isEmpty())
        assertNull(filtered.extras)
        assertNull(filtered.contexts.device?.locale)
        val span = filtered.spans.single()
        assertEquals("activity.load", span.op)
        assertNull(span.data)
        assertTrue(span.tags.isEmpty())
        assertFalse(filtered.contexts.keys().toList().contains("culture"))
    }
}
