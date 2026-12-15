// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.network

import io.ktor.client.HttpClientConfig

data class GatewayFailure(val operationId: String, val statusCode: Int, val traceId: String)

interface GatewayMonitor {
    fun install(config: HttpClientConfig<*>)

    fun onServerError(failure: GatewayFailure)
}
