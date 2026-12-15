// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.network

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.encodedPath
import java.util.UUID

class TraceContextPluginConfig {
    var onServerError: (GatewayFailure) -> Unit = {}
}

val traceContextPlugin =
    createClientPlugin("TraceContextPlugin", ::TraceContextPluginConfig) {
        val onServerError = pluginConfig.onServerError
        on(Send) { request ->
            val traceId = randomHex(length = 32)
            request.headers["traceparent"] = "00-$traceId-${randomHex(length = 16)}-01"

            val call = proceed(request)

            val status = call.response.status.value
            if (status in 500..599) {
                onServerError(
                    GatewayFailure(
                        operationId = GatewayOperations.operationId(
                            request.method,
                            request.url.encodedPath,
                        ),
                        statusCode = status,
                        traceId = traceId,
                    ),
                )
            }

            call
        }
    }

private fun randomHex(length: Int): String =
    UUID.randomUUID().toString().replace("-", "").take(length)
