// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import android.content.Context
import io.sentry.ScopeType
import io.sentry.Sentry
import io.sentry.SentryOptions
import io.sentry.android.core.SentryAndroid
import se.digg.wallet.core.network.GatewayFailure

data class MonitoringConfig(
    val dsn: String,
    val environment: String,
    val gatewayBaseUrl: String,
    val isDebug: Boolean,
)

object SentryMonitoring {
    private const val APP_START_OPERATION = "app.start"

    fun start(context: Context, config: MonitoringConfig) {
        val appStartSampleRate = if (config.isDebug) 1.0 else 0.1
        SentryAndroid.init(context) { options ->
            options.dsn = config.dsn
            options.environment = config.environment
            options.isSendDefaultPii = false
            options.defaultScopeType = ScopeType.ISOLATION
            options.isEnableAutoSessionTracking = true
            options.isAnrEnabled = true
            options.isTombstoneEnabled = true

            options.isAttachScreenshot = false
            options.isAttachViewHierarchy = false
            options.sessionReplay.sessionSampleRate = 0.0
            options.sessionReplay.onErrorSampleRate = 0.0

            options.isEnableAutoActivityLifecycleTracing = true
            options.isEnableStandaloneAppStartTracing = true
            options.tracesSampler = SentryOptions.TracesSamplerCallback { context ->
                if (context.transactionContext.operation == APP_START_OPERATION) {
                    appStartSampleRate
                } else {
                    0.0
                }
            }
            options.isEnableTimeToFullDisplayTracing = false
            options.isEnableFramesTracking = false
            options.isEnableUserInteractionTracing = false
            options.isEnableUserInteractionBreadcrumbs = false
            options.isEnableDatabaseTransactionTracing = false
            options.setTracePropagationTargets(emptyList())
            options.isPropagateTraceparent = false

            options.logs.isEnabled = false

            options.beforeSend = SentryOptions.BeforeSendCallback { event, _ ->
                SentryEventFilter.filter(event)
            }
            options.beforeSendTransaction =
                SentryOptions.BeforeSendTransactionCallback { transaction, _ ->
                    SentryEventFilter.filter(transaction)
                }
            options.beforeBreadcrumb = SentryOptions.BeforeBreadcrumbCallback { breadcrumb, _ ->
                SentryBreadcrumbFilter.filter(breadcrumb, config.gatewayBaseUrl)
            }
            options.logs.beforeSend = SentryOptions.Logs.BeforeSendLogCallback { log ->
                SentryLogFilter.filter(log)
            }
        }
    }

    fun report(failure: GatewayFailure) {
        val status = failure.statusCode.toString()
        Sentry.captureException(GatewayRequestFailed(failure.statusCode)) { scope ->
            scope.setTag("gateway.operation", failure.operationId)
            scope.setTag("gateway.trace_id", failure.traceId)
            scope.setTag("http.status_code", status)
            scope.fingerprint = listOf("gateway", failure.operationId, status)
        }
    }
}
