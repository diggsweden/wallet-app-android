// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.webauth

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class WebAuthenticatorHostTest {

    @Test
    fun `createAuthTabIntent enables ephemeral browsing and targets provider package`() {
        val authTabIntent = createAuthTabIntent("com.android.chrome")

        assertTrue(
            authTabIntent.intent.getBooleanExtra(
                CustomTabsIntent.EXTRA_ENABLE_EPHEMERAL_BROWSING,
                false,
            ),
        )
        assertEquals("com.android.chrome", authTabIntent.intent.`package`)
    }

    @Test
    fun `createEphemeralCustomTabsIntent sets ephemeral extra and package`() {
        val customTabsIntent = createEphemeralCustomTabsIntent("com.android.chrome")

        assertTrue(
            customTabsIntent.intent.getBooleanExtra(
                CustomTabsIntent.EXTRA_ENABLE_EPHEMERAL_BROWSING,
                false,
            ),
        )
        assertEquals("com.android.chrome", customTabsIntent.intent.`package`)
    }

    @Test
    fun `openEphemeralWebUrl launches ephemeral custom tab targeting selected provider`() {
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val shadowPackageManager = Shadows.shadowOf(activity.packageManager)
        val chrome = "com.android.chrome"

        @Suppress("DEPRECATION")
        shadowPackageManager.addResolveInfoForIntent(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = chrome
                    name = "$chrome.MainActivity"
                }
            },
        )
        @Suppress("DEPRECATION")
        shadowPackageManager.addResolveInfoForIntent(
            Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION),
            ResolveInfo().apply {
                serviceInfo = ServiceInfo().apply {
                    packageName = chrome
                    name = "$chrome.CustomTabsService"
                }
                filter = IntentFilter().apply {
                    addCategory(CustomTabsService.CATEGORY_EPHEMERAL_BROWSING)
                }
            },
        )

        val launched = activity.openEphemeralWebUrl("https://issuer.example/pid")

        assertTrue(launched)
        val started = Shadows.shadowOf(activity).nextStartedActivity
        assertEquals(chrome, started.`package`)
        assertTrue(
            started.getBooleanExtra(CustomTabsIntent.EXTRA_ENABLE_EPHEMERAL_BROWSING, false),
        )
    }

    @Test
    fun `openEphemeralWebUrl falls back to ACTION_VIEW without custom tabs provider`() {
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        val launched = activity.openEphemeralWebUrl("https://issuer.example/pid")

        assertTrue(launched)
        val started = Shadows.shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(Uri.parse("https://issuer.example/pid"), started.data)
        assertNull(started.`package`)
    }
}
