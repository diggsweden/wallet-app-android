// SPDX-FileCopyrightText: 2025 Digg - Agency for Digital Government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet

import android.app.Application
import android.content.Context
import dagger.hilt.android.HiltAndroidApp
import se.digg.wallet.core.common.locale.LocaleOverride
import se.digg.wallet.core.common.theme.ThemePreference
import se.digg.wallet.core.monitoring.MonitoringConfig
import se.digg.wallet.core.monitoring.SentryMonitoring
import timber.log.Timber

@HiltAndroidApp
class WalletApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleOverride.wrap(base))
    }

    override fun onCreate() {
        SentryMonitoring.start(
            context = this,
            config = MonitoringConfig(
                dsn = BuildConfig.SENTRY_DSN,
                environment = sentryEnvironment(),
                gatewayBaseUrl = BuildConfig.BASE_URL,
                isDebug = BuildConfig.DEBUG,
            ),
        )
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        ThemePreference.init(this)
    }

    private fun sentryEnvironment(): String = when {
        BuildConfig.FLAVOR == "local" -> "localhost"
        BuildConfig.DEBUG -> "debug"
        else -> "release"
    }
}
