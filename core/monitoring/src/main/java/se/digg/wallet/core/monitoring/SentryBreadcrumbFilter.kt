// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.sentry.Breadcrumb
import java.net.URI

object SentryBreadcrumbFilter {
    private val allowedDataKeys = mapOf(
        "app.lifecycle" to setOf("state"),
        "ui.lifecycle" to setOf("screen"),
        "device.event" to setOf("action"),
        "device.orientation" to setOf("position"),
        "network.event" to setOf("action"),
    )

    private val droppedDeviceActions = setOf(
        "BATTERY_CHANGED",
        "BATTERY_LOW",
        "BATTERY_OKAY",
        "POWER_CONNECTED",
        "POWER_DISCONNECTED",
        "TIMEZONE_CHANGED",
    )

    fun filter(breadcrumb: Breadcrumb, gatewayBaseUrl: String): Breadcrumb? {
        if (breadcrumb.category == "http") {
            return filterHttp(breadcrumb, gatewayBaseUrl)
        }
        val allowedKeys = allowedDataKeys[breadcrumb.category] ?: return null
        if (breadcrumb.category == "device.event" &&
            breadcrumb.getData("action") in droppedDeviceActions
        ) {
            return null
        }
        breadcrumb.message = null
        breadcrumb.data.keys.retainAll(allowedKeys)
        return breadcrumb
    }

    private fun filterHttp(breadcrumb: Breadcrumb, gatewayBaseUrl: String): Breadcrumb? {
        val url = (breadcrumb.getData("url") as? String)
            ?.let { runCatching { URI(it) }.getOrNull() }
            ?: return null
        val gateway = URI("https://$gatewayBaseUrl")
        val gatewayPath = gateway.rawPath.orEmpty().trimEnd('/')
        val path = url.rawPath.orEmpty()
        val isGateway = url.host == gateway.host &&
            (gatewayPath.isEmpty() || path == gatewayPath || path.startsWith("$gatewayPath/"))
        if (!isGateway) {
            return null
        }
        breadcrumb.message = null
        breadcrumb.data.keys.retainAll(setOf("method", "status_code"))
        breadcrumb.setData("path", path)
        return breadcrumb
    }
}
