// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.logging

import android.util.Log
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import se.wallet.client.gateway.client.NetworkError
import se.wallet.client.gateway.client.NetworkResult
import se.wallet.client.gateway.models.ClientLogRequest

@OptIn(ExperimentalCoroutinesApi::class)
class LogQueueTest {

    @Test
    fun `sends queued logs in the order they were logged`() = runTest {
        val sender = FakeLogSender()
        val queue = logQueue(sender)

        queue.enqueue(log("first"))
        queue.enqueue(log("second"))
        runCurrent()

        assertEquals(listOf("first", "second"), sender.sent)
    }

    @Test
    fun `resends a log 30 seconds after a network failure`() = runTest {
        val sender = FakeLogSender(NetworkResult.Failure(NetworkError.Network()))
        val queue = logQueue(sender)

        queue.enqueue(log("offline"))
        runCurrent()
        advanceTimeBy(30.seconds)
        runCurrent()

        assertEquals(listOf("offline", "offline"), sender.sent)
    }

    @Test
    fun `does not resend a failed log before 30 seconds have passed`() = runTest {
        val sender = FakeLogSender(NetworkResult.Failure(NetworkError.Network()))
        val queue = logQueue(sender)

        queue.enqueue(log("offline"))
        runCurrent()
        advanceTimeBy(29.seconds)
        runCurrent()

        assertEquals(listOf("offline"), sender.sent)
    }

    @Test
    fun `drops a log the gateway rejects`() = runTest {
        val sender = FakeLogSender(NetworkResult.Failure(NetworkError.Http(400, "Bad Request")))
        val queue = logQueue(sender)

        queue.enqueue(log("rejected"))
        runCurrent()
        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(listOf("rejected"), sender.sent)
    }

    @Test
    fun `drops the oldest log when the queue is full`() = runTest {
        val sender = FakeLogSender()
        val queue = logQueue(sender, maxQueued = 2)

        queue.enqueue(log("oldest"))
        queue.enqueue(log("middle"))
        queue.enqueue(log("newest"))
        runCurrent()

        assertEquals(listOf("middle", "newest"), sender.sent)
    }

    private fun TestScope.logQueue(sender: LogSender, maxQueued: Int = 200) = LogQueue(
        sender = sender,
        config = RemoteLogConfig(enabled = true, minPriority = Log.DEBUG, maxQueued = maxQueued),
        scope = backgroundScope,
    )

    private fun log(message: String) = ClientLogRequest(message = message)
}
