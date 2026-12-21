// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.SecretKey
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PLAINTEXT = "eyJhbGciOiJFUzI1NiJ9.eyJ2Y3QiOiJwaWQifQ.c2ln~WyJzYWx0IiwibmFtZSJd~"
private const val AAD = "credential:pid-1"
private const val V1_PREFIX = "enc:v1:"
private const val REAL_PID_LENGTH = 38_500

private suspend fun failureOf(block: suspend () -> Unit): Class<out Throwable>? =
    runCatching { block() }.exceptionOrNull()?.javaClass

private fun String.withCharChangedAt(index: Int): String =
    replaceRange(index, index + 1, if (this[index] == 'A') "B" else "A")

class FieldCipherTest {

    private val keys = FakeFieldKeyStore()
    private val cipher = FieldCipher(keys)

    @Test
    fun `a decrypted value matches the text that was encrypted`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)

        assertEquals(PLAINTEXT, cipher.decrypt(stored, AAD))
    }

    @Test
    fun `an encrypted value is stored in the v1 format`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)

        assertTrue(stored.startsWith(V1_PREFIX))
    }

    @Test
    fun `an encrypted value does not reveal the plain text`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)

        assertFalse(stored.contains(PLAINTEXT))
    }

    @Test
    fun `the same text encrypts to a different value each time`() = runTest {
        val first = cipher.encrypt(PLAINTEXT, AAD)
        val second = cipher.encrypt(PLAINTEXT, AAD)

        assertNotEquals(first, second)
    }

    @Test
    fun `an encrypted value counts as encrypted`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)

        assertTrue(cipher.isEncrypted(stored))
    }

    @Test
    fun `a plain credential does not count as encrypted`() {
        assertFalse(cipher.isEncrypted(PLAINTEXT))
    }

    @Test
    fun `a value the size of a real PID decrypts to the same text`() = runTest {
        val pid = "x".repeat(REAL_PID_LENGTH)

        val stored = cipher.encrypt(pid, AAD)

        assertEquals(pid, cipher.decrypt(stored, AAD))
    }

    @Test
    fun `a value encrypted for one credential cannot be decrypted for another`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, "credential:pid-1")

        val failure = failureOf { cipher.decrypt(stored, "credential:pid-2") }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a changed value cannot be decrypted`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)
        val changed = stored.withCharChangedAt(V1_PREFIX.length + 20)

        val failure = failureOf { cipher.decrypt(changed, AAD) }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a value cannot be decrypted once its key is gone`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)
        keys.key = null

        val failure = failureOf { cipher.decrypt(stored, AAD) }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a value cannot be decrypted with a newly created key`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)
        keys.key = null
        keys.getOrCreate()

        val failure = failureOf { cipher.decrypt(stored, AAD) }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a key that can no longer be loaded makes the value undecryptable`() = runTest {
        val stored = cipher.encrypt(PLAINTEXT, AAD)
        val unloadable = FieldCipher(
            object : FieldKeyStore {
                override fun get(): SecretKey? = throw UnrecoverableKeyException()
                override fun getOrCreate(): SecretKey = throw UnrecoverableKeyException()
            },
        )

        val failure = failureOf { unloadable.decrypt(stored, AAD) }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a value that is not valid Base64 is reported as undecryptable`() = runTest {
        keys.getOrCreate()

        val failure = failureOf { cipher.decrypt("${V1_PREFIX}not base64!", AAD) }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a value too short to hold an IV and a tag is reported as undecryptable`() = runTest {
        keys.getOrCreate()
        val tooShort = V1_PREFIX + Base64.getEncoder().encodeToString(ByteArray(27))

        val failure = failureOf { cipher.decrypt(tooShort, AAD) }

        assertEquals(FieldDecryptionException::class.java, failure)
    }

    @Test
    fun `a value in an unknown format is rejected without reporting it as undecryptable`() =
        runTest {
            val failure = failureOf { cipher.decrypt("enc:v2:AAAA", AAD) }

            assertEquals(IllegalStateException::class.java, failure)
        }
}
