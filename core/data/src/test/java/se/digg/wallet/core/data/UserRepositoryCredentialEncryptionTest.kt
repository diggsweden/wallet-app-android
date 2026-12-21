// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import se.digg.wallet.core.crypto.FakeFieldKeyStore
import se.digg.wallet.core.crypto.FieldCipher
import se.digg.wallet.core.crypto.FieldDecryptionException
import se.digg.wallet.core.database.User
import se.digg.wallet.core.database.UserDao
import se.digg.wallet.core.model.CredentialDisplayData
import se.digg.wallet.core.model.SavedCredential
import se.digg.wallet.core.network.DeviceAuthenticator
import se.digg.wallet.core.network.SessionManager
import se.wallet.client.gateway.client.PublicAuthSessionChallengeClient
import se.wallet.client.gateway.client.PublicAuthSessionResponseClient

private const val PLAINTEXT = "eyJhbGciOiJFUzI1NiJ9.eyJ2Y3QiOiJwaWQifQ.c2ln~WyJzYWx0IiwibmFtZSJd~"
private const val V1_PREFIX = "enc:v1:"

private class FakeUserDao : UserDao {
    val stored = MutableStateFlow<User?>(null)

    override suspend fun get(): User? = stored.value

    override suspend fun upsert(user: User) {
        stored.value = user
    }

    override fun observe(): Flow<User?> = stored

    override suspend fun clear() {
        stored.value = null
    }
}

private suspend fun failureOf(block: suspend () -> Unit): Class<out Throwable>? =
    runCatching { block() }.exceptionOrNull()?.javaClass

private fun String.withCharChangedAt(index: Int): String =
    replaceRange(index, index + 1, if (this[index] == 'A') "B" else "A")

class UserRepositoryCredentialEncryptionTest {

    private val dao = FakeUserDao()
    private val keys = FakeFieldKeyStore()
    private val httpClient = HttpClient(MockEngine { respondError(HttpStatusCode.NotFound) })
    private val repository = UserRepository(
        userDao = dao,
        gatewayClient = httpClient,
        sessionManager = SessionManager(
            challengeClient = PublicAuthSessionChallengeClient(httpClient),
            validateClient = PublicAuthSessionResponseClient(httpClient),
            authenticator = object : DeviceAuthenticator {
                override suspend fun getAccountId(): String = "account-1"
                override suspend fun getDeviceKeyId(): String = "key-1"
                override suspend fun signChallenge(nonce: String): String = "signature"
            },
        ),
        credentialCipher = FieldCipher(keys),
        wipeKeystore = {},
    )

    private val credential = SavedCredential(
        id = "pid-1",
        compactSerialized = PLAINTEXT,
        claimDisplayNames = mapOf("given_name" to "Förnamn"),
        issuer = null,
        type = "urn:eudi:pid:1",
        displayData = CredentialDisplayData(name = "PID"),
        keyId = "key-1",
    )

    private fun storedCredential(): SavedCredential =
        checkNotNull(dao.stored.value).credentials.single()

    private fun storeWithCredential(compactSerialized: String) {
        dao.stored.value = User(
            accountId = "account-1",
            credentials = listOf(credential.copy(compactSerialized = compactSerialized)),
        )
    }

    @Test
    fun `a saved credential reaches the database encrypted`() = runTest {
        repository.addCredentials(listOf(credential))

        val stored = storedCredential().compactSerialized
        assertTrue(stored.startsWith(V1_PREFIX))
        assertFalse(stored.contains(PLAINTEXT))
    }

    @Test
    fun `only the compact credential is encrypted and the display data stays readable`() = runTest {
        repository.addCredentials(listOf(credential))

        val stored = storedCredential()
        assertEquals(credential, stored.copy(compactSerialized = credential.compactSerialized))
    }

    @Test
    fun `the user flow shows saved credentials as plain text`() = runTest {
        repository.addCredentials(listOf(credential))

        val user = repository.user.first()

        assertEquals(PLAINTEXT, user?.credentials?.single()?.compactSerialized)
    }

    @Test
    fun `a plain credential from an earlier version is encrypted the first time it is read`() =
        runTest {
            storeWithCredential(PLAINTEXT)

            repository.getUser()

            assertTrue(storedCredential().compactSerialized.startsWith(V1_PREFIX))
        }

    @Test
    fun `an account update stores the credential encrypted exactly once`() = runTest {
        repository.addCredentials(listOf(credential))

        repository.setAccountId("account-2")

        assertTrue(storedCredential().compactSerialized.startsWith(V1_PREFIX))
        assertEquals(PLAINTEXT, repository.getCredentials().single().compactSerialized)
    }

    @Test
    fun `a lost credential key marks the user for reset`() = runTest {
        repository.addCredentials(listOf(credential))
        keys.key = null

        val user = repository.getUser()

        assertEquals(true, user?.isReset)
    }

    @Test
    fun `a lost credential key leaves no credentials to read`() = runTest {
        repository.addCredentials(listOf(credential))
        keys.key = null

        val credentials = repository.getCredentials()

        assertTrue(credentials.isEmpty())
    }

    @Test
    fun `the user flow marks the user for reset when the credential key is lost`() = runTest {
        repository.addCredentials(listOf(credential))
        keys.key = null

        val user = repository.user.first()

        assertEquals(true, user?.isReset)
    }

    @Test
    fun `the credential flow is empty when the credential key is lost`() = runTest {
        repository.addCredentials(listOf(credential))
        keys.key = null

        val credentials = repository.credentials.first()

        assertTrue(credentials.isEmpty())
    }

    @Test
    fun `a replaced credential key marks the user for reset`() = runTest {
        repository.addCredentials(listOf(credential))
        keys.key = null
        keys.getOrCreate()

        val user = repository.getUser()

        assertEquals(true, user?.isReset)
    }

    @Test
    fun `a changed credential marks the user for reset`() = runTest {
        repository.addCredentials(listOf(credential))
        val encrypted = storedCredential().compactSerialized
        storeWithCredential(encrypted.withCharChangedAt(V1_PREFIX.length + 20))

        val user = repository.getUser()

        assertEquals(true, user?.isReset)
    }

    @Test
    fun `reading with a lost credential key leaves the database unchanged`() = runTest {
        repository.addCredentials(listOf(credential))
        val before = dao.stored.value
        keys.key = null

        repository.getUser()

        assertEquals(before, dao.stored.value)
    }

    @Test
    fun `an update is refused while the credential key is lost`() = runTest {
        repository.addCredentials(listOf(credential))
        val before = dao.stored.value
        keys.key = null

        val failure = failureOf { repository.setAccountId("account-2") }

        assertEquals(FieldDecryptionException::class.java, failure)
        assertEquals(before, dao.stored.value)
    }

    @Test
    fun `a credential in an unknown format fails to load instead of resetting the wallet`() =
        runTest {
            storeWithCredential("enc:v2:AAAA")

            val failure = failureOf { repository.getUser() }

            assertEquals(IllegalStateException::class.java, failure)
        }
}
