// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

import io.ktor.client.HttpClientConfig
import io.sentry.ktorClient.SentryKtorClientPlugin
import javax.inject.Inject
import se.digg.wallet.core.network.GatewayFailure
import se.digg.wallet.core.network.GatewayMonitor

class SentryGatewayMonitor @Inject constructor() : GatewayMonitor {
    override fun install(config: HttpClientConfig<*>) {
        config.install(SentryKtorClientPlugin) {
            captureFailedRequests = false
        }
    }

    override fun onServerError(failure: GatewayFailure) {
        SentryMonitoring.report(failure)
    }
}
