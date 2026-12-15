// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.network.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import se.digg.wallet.core.network.GatewayMonitor

@Module
@InstallIn(SingletonComponent::class)
interface GatewayMonitorModule {
    @Multibinds
    fun gatewayMonitors(): Set<GatewayMonitor>
}
