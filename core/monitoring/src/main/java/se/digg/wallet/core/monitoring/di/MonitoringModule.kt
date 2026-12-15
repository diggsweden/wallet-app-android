// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import se.digg.wallet.core.monitoring.SentryGatewayMonitor
import se.digg.wallet.core.network.GatewayMonitor

@Module
@InstallIn(SingletonComponent::class)
interface MonitoringModule {
    @Binds
    @IntoSet
    fun bindGatewayMonitor(monitor: SentryGatewayMonitor): GatewayMonitor
}
