// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.sentry.SentryBaseEvent
import io.sentry.SentryEvent
import io.sentry.SpanContext
import io.sentry.protocol.App
import io.sentry.protocol.Contexts
import io.sentry.protocol.Device
import io.sentry.protocol.OperatingSystem
import io.sentry.protocol.SentryException
import io.sentry.protocol.SentryTransaction
import io.sentry.protocol.User

object SentryEventFilter {
    private val allowedTags = setOf(
        "gateway.operation",
        "gateway.trace_id",
        "http.status_code",
    )

    private val safeThreadName = Regex("[A-Za-z0-9 _.#-]+")

    fun filter(event: SentryEvent): SentryEvent {
        filterBase(event)
        event.message = null
        event.setModules(null)
        event.transaction = null
        val codes = errorCodes(event.throwable)
        event.exceptions?.forEach { exception ->
            exception.value = (codes[exception.module to exception.type] ?: signalNumber(exception))
                ?.let { "Code: $it" }
            exception.mechanism?.description = null
            exception.mechanism?.data = null
            exception.mechanism?.helpLink = null
        }
        event.threads?.forEach { thread ->
            if (thread.name?.matches(safeThreadName) != true) {
                thread.name = null
            }
        }
        return event
    }

    fun filter(transaction: SentryTransaction): SentryTransaction {
        filterBase(transaction)
        transaction.spans.forEach { span ->
            span.data = null
            span.tags.clear()
        }
        return transaction
    }

    private fun filterBase(event: SentryBaseEvent) {
        event.extras = null
        event.serverName = null
        event.request = null
        event.tags = event.tags?.filterKeys { it in allowedTags }
        event.user = event.user?.id?.let { id -> User().apply { this.id = id } }
        filterContexts(event.contexts)
    }

    private fun filterContexts(contexts: Contexts) {
        val app = contexts.app?.let(::allowedApp)
        val device = contexts.device?.let(::allowedDevice)
        val os = contexts.operatingSystem?.let(::allowedOs)
        val trace = contexts.trace?.let(::allowedTrace)
        val flags = contexts.featureFlags
        contexts.clear()
        app?.let(contexts::setApp)
        device?.let(contexts::setDevice)
        os?.let(contexts::setOperatingSystem)
        trace?.let(contexts::setTrace)
        flags?.let(contexts::setFeatureFlags)
    }

    private fun allowedApp(source: App) = App().apply {
        appIdentifier = source.appIdentifier
        appVersion = source.appVersion
        appBuild = source.appBuild
        buildType = source.buildType
        inForeground = source.inForeground
        startType = source.startType
    }

    private fun allowedDevice(source: Device) = Device().apply {
        family = source.family
        manufacturer = source.manufacturer
        brand = source.brand
        model = source.model
        modelId = source.modelId
        archs = source.archs
        setSimulator(source.isSimulator)
        memorySize = source.memorySize
        freeMemory = source.freeMemory
        usableMemory = source.usableMemory
        setLowMemory(source.isLowMemory)
        storageSize = source.storageSize
        freeStorage = source.freeStorage
    }

    private fun allowedOs(source: OperatingSystem) = OperatingSystem().apply {
        name = source.name
        version = source.version
        build = source.build
        setRooted(source.isRooted)
    }

    private fun allowedTrace(source: SpanContext) = SpanContext(source).apply {
        description = null
        tags.clear()
        data.clear()
        unknown = null
    }

    private fun errorCodes(throwable: Throwable?): Map<Pair<String?, String?>, Int> =
        generateSequence(throwable) { it.cause }
            .filterIsInstance<CodedError>()
            .associate { error ->
                val type = (error as Throwable).javaClass
                (type.`package`?.name to type.simpleName) to error.code
            }

    private fun signalNumber(exception: SentryException): Any? =
        exception.mechanism?.meta?.get("number")
}
