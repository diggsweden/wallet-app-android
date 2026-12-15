// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.network

import io.ktor.http.HttpMethod
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class GatewayOperationsTest {

    private fun operationsInSpec(): Set<GatewayOperation> {
        val operations = mutableSetOf<GatewayOperation>()
        var path: String? = null
        var method: HttpMethod? = null
        File("src/main/openapi/client-gateway.yaml").forEachLine { line ->
            Regex("^ {2}(/\\S*):\\s*$").find(line)?.let { path = it.groupValues[1] }
            Regex("^ {4}(get|post|put|patch|delete):\\s*$").find(line)?.let {
                method = HttpMethod.parse(it.groupValues[1].uppercase())
            }
            Regex("^ {6}operationId:\\s*(\\S+)\\s*$").find(line)?.let {
                operations += GatewayOperation(
                    requireNotNull(method),
                    requireNotNull(path),
                    it.groupValues[1],
                )
            }
        }
        return operations
    }

    @Test
    fun `the operation table matches every operation in the OpenAPI spec`() {
        assertEquals(operationsInSpec(), GatewayOperations.all.toSet())
    }

    @Test
    fun `a path parameter matches any value in its segment`() {
        assertEquals(
            "getResult",
            GatewayOperations.operationId(HttpMethod.Get, "/hsm/v0/requests/3f2c"),
        )
    }

    @Test
    fun `the method is part of the match`() {
        assertEquals(
            GatewayOperations.UNKNOWN,
            GatewayOperations.operationId(HttpMethod.Get, "/v0/accounts"),
        )
    }

    @Test
    fun `an empty path parameter does not match`() {
        assertEquals(
            GatewayOperations.UNKNOWN,
            GatewayOperations.operationId(HttpMethod.Get, "/hsm/v0/requests/"),
        )
    }
}
