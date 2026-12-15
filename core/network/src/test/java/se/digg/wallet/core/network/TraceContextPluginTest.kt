// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceContextPluginTest {

    private val requests = mutableListOf<HttpRequestData>()
    private val failures = mutableListOf<GatewayFailure>()

    private fun client(status: HttpStatusCode, baseUrl: String = "gateway.example") = HttpClient(
        MockEngine { request ->
            requests += request
            respond(content = "", status = status)
        },
    ) {
        defaultRequest {
            url {
                protocol = URLProtocol.HTTPS
                host = baseUrl
            }
        }
        install(traceContextPlugin) {
            onServerError = { failures += it }
        }
    }

    private fun traceparent(index: Int = 0): String =
        requireNotNull(requests[index].headers["traceparent"])

    private fun traceId(traceparent: String): String = traceparent.split('-')[1]

    @Test
    fun `a request gets a W3C traceparent header`() = runTest {
        client(HttpStatusCode.OK).get("/util/v0/client-configs")

        val traceparent = traceparent()
        assertTrue(traceparent.matches(Regex("00-[0-9a-f]{32}-[0-9a-f]{16}-01")))
        assertFalse(traceparent.contains("-00000000000000000000000000000000-"))
        assertFalse(traceparent.contains("-0000000000000000-"))
    }

    @Test
    fun `every request gets its own trace id`() = runTest {
        val client = client(HttpStatusCode.OK)
        client.get("/util/v0/client-configs")
        client.get("/util/v0/client-configs")

        assertNotEquals(traceId(traceparent(0)), traceId(traceparent(1)))
    }

    @Test
    fun `a server error is reported with the operation and the request's trace id`() = runTest {
        client(HttpStatusCode.ServiceUnavailable).get("/util/v0/client-configs")

        assertEquals(
            listOf(
                GatewayFailure(
                    operationId = "getClientConfig",
                    statusCode = 503,
                    traceId = traceId(traceparent()),
                ),
            ),
            failures,
        )
    }

    @Test
    fun `a server error from a local gateway with a path in its base url is reported`() = runTest {
        client(HttpStatusCode.InternalServerError, baseUrl = "localhost/wallet-client-gateway")
            .get("/hsm/v0/requests/abc-123")

        assertEquals(listOf("getResult"), failures.map { it.operationId })
    }

    @Test
    fun `a server error on a path outside the spec is reported as unknown`() = runTest {
        client(HttpStatusCode.BadGateway).get("/not/in/the/spec")

        assertEquals(listOf(GatewayOperations.UNKNOWN), failures.map { it.operationId })
    }

    @Test
    fun `a response below 500 is not reported`() = runTest {
        listOf(HttpStatusCode.OK, HttpStatusCode.NotFound, HttpStatusCode.Forbidden).forEach {
            client(it).get("/util/v0/client-configs")
        }

        assertEquals(emptyList<GatewayFailure>(), failures)
    }
}
