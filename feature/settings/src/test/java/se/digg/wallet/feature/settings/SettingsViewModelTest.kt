// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.feature.settings

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import se.digg.wallet.core.data.AccountManager

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()) :
    TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeAccountManager : AccountManager {
    var wipeAllCallCount = 0
    var gate: CompletableDeferred<Unit>? = null
    var errorToThrow: Exception? = null

    override suspend fun wipeAll() {
        wipeAllCallCount++
        gate?.await()
        errorToThrow?.let { throw it }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun onLogout_callsWipeAllAndEmitsLocalStorageCleared() = runTest {
        val accountManager = FakeAccountManager()
        val viewModel = SettingsViewModel(accountManager = accountManager)

        viewModel.events.test {
            viewModel.onLogout()

            val event = awaitItem()
            assertEquals(SettingsUiEvent.LocalStorageCleared, event)
            assertEquals(1, accountManager.wipeAllCallCount)
        }
    }

    @Test
    fun onLogout_ignoresDuplicateCallsWhileInProgress() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val accountManager = FakeAccountManager().apply {
            gate = CompletableDeferred()
        }
        val viewModel = SettingsViewModel(accountManager = accountManager)

        viewModel.events.test {
            viewModel.onLogout()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isLoggingOut)

            viewModel.onLogout()
            advanceUntilIdle()
            assertEquals(1, accountManager.wipeAllCallCount)

            accountManager.gate?.complete(Unit)
            advanceUntilIdle()

            assertEquals(SettingsUiEvent.LocalStorageCleared, awaitItem())
            assertEquals(1, accountManager.wipeAllCallCount)
        }
    }

    @Test
    fun onLogout_whenWipeFails_setsErrorAndDoesNotEmitClearEvent() = runTest {
        val accountManager = FakeAccountManager().apply {
            errorToThrow = IllegalStateException("Keystore error")
        }
        val viewModel = SettingsViewModel(accountManager = accountManager)

        viewModel.events.test {
            viewModel.onLogout()

            expectNoEvents()
            assertFalse(viewModel.uiState.value.isLoggingOut)
            assertTrue(viewModel.uiState.value.logoutFailed)

            viewModel.onDismissLogoutError()
            assertFalse(viewModel.uiState.value.logoutFailed)

            accountManager.errorToThrow = null
            viewModel.onLogout()
            assertEquals(SettingsUiEvent.LocalStorageCleared, awaitItem())
            assertFalse(viewModel.uiState.value.logoutFailed)
        }
    }

    @Test
    fun initialViewModel_emitsNoEvents() = runTest {
        val accountManager = FakeAccountManager()
        val viewModel = SettingsViewModel(accountManager = accountManager)

        viewModel.events.test {
            expectNoEvents()
            assertEquals(0, accountManager.wipeAllCallCount)
        }
    }
}
