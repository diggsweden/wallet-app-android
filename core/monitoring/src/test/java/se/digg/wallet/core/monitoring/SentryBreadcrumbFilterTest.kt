// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.sentry.Breadcrumb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SentryBreadcrumbFilterTest {

    private val gateway = "client-gateway.example"
    private val localGateway = "localhost/wallet-client-gateway"

    private fun breadcrumb(category: String?, vararg data: Pair<String, Any>) = Breadcrumb().apply {
        this.category = category
        message = "free text"
        data.forEach { (key, value) -> setData(key, value) }
    }

    private fun httpBreadcrumb(url: String) = breadcrumb(
        "http",
        "url" to url,
        "method" to "POST",
        "status_code" to 503,
        "http.query" to "token=abc",
        "http.response_content_length" to 12L,
    )

    private fun filter(breadcrumb: Breadcrumb, gatewayBaseUrl: String = gateway) =
        SentryBreadcrumbFilter.filter(breadcrumb, gatewayBaseUrl)

    @Test
    fun `app lifecycle keeps its state without a message`() {
        val filtered = filter(breadcrumb("app.lifecycle", "state" to "foreground"))

        assertNull(filtered?.message)
        assertEquals(mapOf("state" to "foreground"), filtered?.data)
    }

    @Test
    fun `a screen change keeps only the screen name`() {
        val filtered = filter(
            breadcrumb("ui.lifecycle", "screen" to "MainActivity", "state" to "resumed"),
        )

        assertEquals(mapOf("screen" to "MainActivity"), filtered?.data)
    }

    @Test
    fun `a device event keeps only its action`() {
        val filtered = filter(breadcrumb("device.event", "action" to "LOW_MEMORY", "level" to 40))

        assertEquals(mapOf("action" to "LOW_MEMORY"), filtered?.data)
    }

    @Test
    fun `battery and timezone events are dropped`() {
        listOf("BATTERY_CHANGED", "POWER_CONNECTED", "TIMEZONE_CHANGED").forEach { action ->
            assertNull(action, filter(breadcrumb("device.event", "action" to action)))
        }
    }

    @Test
    fun `orientation and connectivity are kept`() {
        assertEquals(
            mapOf("position" to "portrait"),
            filter(breadcrumb("device.orientation", "position" to "portrait"))?.data,
        )
        assertEquals(
            mapOf("action" to "NETWORK_LOST"),
            filter(
                breadcrumb("network.event", "action" to "NETWORK_LOST", "vpn_active" to true),
            )?.data,
        )
    }

    @Test
    fun `taps, logcat and unknown categories are dropped`() {
        listOf("ui.click", "Logcat", "navigation", "sentry.transaction", null).forEach {
            assertNull(it, filter(breadcrumb(it)))
        }
    }

    @Test
    fun `a gateway request keeps only method, status code and path`() {
        val filtered = filter(httpBreadcrumb("https://client-gateway.example/hsm/v0/requests"))

        assertNull(filtered?.message)
        assertEquals(
            mapOf("method" to "POST", "status_code" to 503, "path" to "/hsm/v0/requests"),
            filtered?.data,
        )
    }

    @Test
    fun `a local gateway request is matched on host and base path`() {
        val filtered = filter(
            httpBreadcrumb("https://localhost/wallet-client-gateway/v0/accounts"),
            gatewayBaseUrl = localGateway,
        )

        assertNotNull(filtered)
        assertEquals("/wallet-client-gateway/v0/accounts", filtered?.getData("path"))
    }

    @Test
    fun `a request to another service on the same host as the local gateway is dropped`() {
        assertNull(
            filter(
                httpBreadcrumb("https://localhost/pid-issuer/credential"),
                gatewayBaseUrl = localGateway,
            ),
        )
    }

    @Test
    fun `requests to other hosts are dropped`() {
        assertNull(filter(httpBreadcrumb("https://issuer.example/credential")))
        assertNull(filter(httpBreadcrumb("https://client-gateway.example.evil.com/v0")))
    }

    @Test
    fun `an http breadcrumb without a url is dropped`() {
        assertNull(filter(breadcrumb("http", "method" to "GET")))
    }
}
