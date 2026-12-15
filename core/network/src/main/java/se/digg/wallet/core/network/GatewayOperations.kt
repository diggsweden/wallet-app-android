// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.network

import io.ktor.http.HttpMethod

internal data class GatewayOperation(val method: HttpMethod, val path: String, val id: String) {
    private val segments = path.split('/')

    fun matches(method: HttpMethod, path: String): Boolean {
        val requestSegments = path.split('/')
        return method == this.method &&
            requestSegments.size == segments.size &&
            segments.zip(requestSegments).all { (template, actual) ->
                template == actual || (template.startsWith('{') && actual.isNotEmpty())
            }
    }
}

internal object GatewayOperations {
    const val UNKNOWN = "unknown"

    val all = listOf(
        GatewayOperation(HttpMethod.Get, "/api-info", "getApiInfo"),
        GatewayOperation(HttpMethod.Get, "/util/v0/client-configs", "getClientConfig"),
        GatewayOperation(HttpMethod.Get, "/util/v0/maintenance-windows", "getMaintenanceWindow"),
        GatewayOperation(HttpMethod.Post, "/v0/accounts", "createAccount"),
        GatewayOperation(HttpMethod.Get, "/public/auth/session/challenge", "initChallenge"),
        GatewayOperation(HttpMethod.Post, "/public/auth/session/response", "validateChallenge"),
        GatewayOperation(
            HttpMethod.Post,
            "/attestation/v0/key-attestations",
            "createKeyAttestation",
        ),
        GatewayOperation(
            HttpMethod.Post,
            "/attestation/v0/wallet-instance-attestations",
            "createWalletInstanceAttestation",
        ),
        GatewayOperation(HttpMethod.Post, "/hsm/v0/requests", "createRequest"),
        GatewayOperation(HttpMethod.Get, "/hsm/v0/requests/{id}", "getResult"),
        GatewayOperation(HttpMethod.Post, "/hsm/v0/device-states", "saveState"),
        GatewayOperation(HttpMethod.Get, "/trust/v0/lote-providers", "getLoteProviders"),
    )

    fun operationId(method: HttpMethod, path: String): String =
        all.firstOrNull { it.matches(method, path) }?.id ?: UNKNOWN
}
