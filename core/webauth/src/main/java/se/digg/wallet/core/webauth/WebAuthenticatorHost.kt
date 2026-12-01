// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.webauth

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.browser.auth.AuthTabIntent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import se.digg.wallet.core.common.extensions.openWebUrl

fun ComponentActivity.hostWebAuthenticator(authenticator: BrowserWebAuthenticator) {
    val authTabLauncher = AuthTabIntent.registerActivityResultLauncher(this) { result ->
        authenticator.onAuthTabResult(result)
    }

    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            authenticator.browserRequests.collect { request ->
                try {
                    launchBrowser(request, authTabLauncher)
                } catch (e: Exception) {
                    authenticator.onLaunchFailed(e)
                }
            }
        }
    }

    lifecycle.addObserver(
        object : DefaultLifecycleObserver {
            override fun onPause(owner: LifecycleOwner) {
                if (!isChangingConfigurations) {
                    authenticator.onHostPaused()
                }
            }

            override fun onResume(owner: LifecycleOwner) {
                authenticator.onHostResumed()
            }
        },
    )
}

fun Context.openEphemeralWebUrl(url: String): Boolean {
    val provider = selectCustomTabsProvider(this)
        ?: return openWebUrl(url)

    return try {
        val customTabsIntent = createEphemeralCustomTabsIntent(provider.packageName).apply {
            if (this@openEphemeralWebUrl !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        customTabsIntent.launchUrl(this, url.toUri())
        true
    } catch (_: ActivityNotFoundException) {
        openWebUrl(url)
    }
}

internal fun createAuthTabIntent(providerPackage: String): AuthTabIntent = AuthTabIntent.Builder()
    .setEphemeralBrowsingEnabled(true)
    .build()
    .apply { intent.setPackage(providerPackage) }

internal fun createEphemeralCustomTabsIntent(providerPackage: String): CustomTabsIntent =
    CustomTabsIntent.Builder()
        .setEphemeralBrowsingEnabled(true)
        .setShowTitle(false)
        .setUrlBarHidingEnabled(true)
        .build()
        .apply { intent.setPackage(providerPackage) }

private fun Activity.launchBrowser(
    request: BrowserRequest,
    authTabLauncher: ActivityResultLauncher<Intent>,
) {
    when (request) {
        is BrowserRequest.AuthTab -> {
            createAuthTabIntent(request.providerPackage)
                .launch(authTabLauncher, request.url, request.callbackScheme)
        }

        is BrowserRequest.CustomTab -> {
            createEphemeralCustomTabsIntent(request.providerPackage)
                .launchUrl(this, request.url)
        }

        is BrowserRequest.External -> {
            startActivity(
                Intent(Intent.ACTION_VIEW, request.url).addCategory(Intent.CATEGORY_BROWSABLE),
            )
        }
    }
}
