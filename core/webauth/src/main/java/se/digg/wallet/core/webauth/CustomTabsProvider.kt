// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.webauth

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsService
import androidx.core.net.toUri
import timber.log.Timber

data class CustomTabsProvider(
    val packageName: String,
    val supportsAuthTab: Boolean,
    val supportsEphemeralBrowsing: Boolean,
)

fun getCustomTabsProvider(context: Context): String? =
    selectCustomTabsProvider(context)?.packageName

fun selectCustomTabsProvider(context: Context): CustomTabsProvider? {
    val packageManager = context.packageManager

    val defaultBrowser = packageManager.resolveActivity(
        Intent(Intent.ACTION_VIEW, "https://example.com".toUri()),
        0,
    )?.activityInfo?.packageName?.takeUnless { it == "android" }

    val servicePackages = packageManager.queryIntentServices(
        Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION),
        PackageManager.GET_RESOLVED_FILTER,
    ).mapNotNull { it.serviceInfo?.packageName }.toMutableSet()

    if (defaultBrowser != null && defaultBrowser !in servicePackages) {
        val defaultService = packageManager.queryIntentServices(
            Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION).setPackage(defaultBrowser),
            PackageManager.GET_RESOLVED_FILTER,
        ).firstOrNull()?.serviceInfo?.packageName
        if (defaultService != null) {
            servicePackages += defaultService
        }
    }

    if (servicePackages.isEmpty()) return null

    val selected = servicePackages
        .map { pkg ->
            CustomTabsProvider(
                packageName = pkg,
                supportsAuthTab = CustomTabsClient.isAuthTabSupported(context, pkg),
                supportsEphemeralBrowsing =
                    CustomTabsClient.isEphemeralBrowsingSupported(context, pkg),
            )
        }
        .maxWithOrNull(
            compareBy<CustomTabsProvider>(
                { it.supportsEphemeralBrowsing },
                { it.supportsAuthTab },
                { it.packageName == defaultBrowser },
            ),
        )

    selected?.let {
        Timber.d(
            "CustomTabs provider=%s, ephemeral=%s, authTab=%s (default=%s)",
            it.packageName,
            it.supportsEphemeralBrowsing,
            it.supportsAuthTab,
            defaultBrowser,
        )
    }

    return selected
}
