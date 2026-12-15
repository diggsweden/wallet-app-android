// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import java.io.File
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private class FakeWrappingKeyStore : WrappingKeyStore {
    var key: SecretKey? = null
    var failure: Exception? = null

    override fun get(): SecretKey? {
        failure?.let { throw it }
        return key
    }

    override fun create(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also { key = it }

    override fun delete() {
        key = null
    }
}

private fun ByteArray.containsSequence(other: ByteArray): Boolean =
    (0..size - other.size).any { start -> other.indices.all { this[start + it] == other[it] } }

class DatabaseKeyProviderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val wrappingKeys = FakeWrappingKeyStore()

    private val keyFile get() = File(folder.root, "app-db.key")

    private fun provider() = DatabaseKeyProvider(keyFile, wrappingKeys)

    private fun changeKeyFile(change: (ByteArray) -> ByteArray) {
        keyFile.writeBytes(change(keyFile.readBytes()))
    }

    @Test
    fun `a new database key is 32 bytes`() {
        val key = provider().getOrCreateKey()

        assertEquals(32, key.size)
    }

    @Test
    fun `a created key is returned again after the app restarts`() {
        val created = provider().getOrCreateKey()

        val read = provider().getOrCreateKey()

        assertArrayEquals(created, read)
    }

    @Test
    fun `the stored key file is 61 bytes`() {
        provider().getOrCreateKey()

        assertEquals(61L, keyFile.length())
    }

    @Test
    fun `the stored key file starts with format version 1`() {
        provider().getOrCreateKey()

        assertEquals(1.toByte(), keyFile.readBytes().first())
    }

    @Test
    fun `the stored key file does not contain the key in plain form`() {
        val key = provider().getOrCreateKey()

        val stored = keyFile.readBytes()

        assertFalse(stored.containsSequence(key))
    }

    @Test
    fun `no temporary file is left after the key is stored`() {
        provider().getOrCreateKey()

        assertEquals(listOf("app-db.key"), folder.root.list()?.toList())
    }

    @Test
    fun `there is no key before one is created`() {
        assertFalse(provider().hasKey())
    }

    @Test
    fun `there is a key after one is created`() {
        val provider = provider()

        provider.getOrCreateKey()

        assertTrue(provider.hasKey())
    }

    @Test
    fun `a key file changed on disk counts as a lost key`() {
        provider().getOrCreateKey()
        changeKeyFile { bytes -> bytes.also { it[it.lastIndex] = (it.last() + 1).toByte() } }

        assertThrows(DatabaseKeyLostException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `a key file of the wrong size counts as a lost key`() {
        provider().getOrCreateKey()
        changeKeyFile { it.copyOf(it.size - 1) }

        assertThrows(DatabaseKeyLostException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `an empty key file counts as a lost key`() {
        keyFile.writeBytes(ByteArray(0))

        assertThrows(DatabaseKeyLostException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `a key file with an unknown format version is not treated as a lost key`() {
        provider().getOrCreateKey()
        changeKeyFile { bytes -> bytes.also { it[0] = 2 } }

        assertThrows(IllegalStateException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `a missing wrapping key counts as a lost key`() {
        provider().getOrCreateKey()
        wrappingKeys.delete()

        assertThrows(DatabaseKeyLostException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `an unrecoverable wrapping key counts as a lost key`() {
        provider().getOrCreateKey()
        wrappingKeys.failure = UnrecoverableKeyException("Simulated Keystore failure")

        assertThrows(DatabaseKeyLostException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `a key file wrapped by a replaced wrapping key counts as a lost key`() {
        provider().getOrCreateKey()
        wrappingKeys.create()

        assertThrows(DatabaseKeyLostException::class.java) { provider().getOrCreateKey() }
    }

    @Test
    fun `a deleted key leaves no key file`() {
        val provider = provider()
        provider.getOrCreateKey()

        provider.deleteKey()

        assertFalse(keyFile.exists())
    }

    @Test
    fun `a deleted key also removes the wrapping key`() {
        val provider = provider()
        provider.getOrCreateKey()

        provider.deleteKey()

        assertNull(wrappingKeys.key)
    }

    @Test
    fun `a key created after a delete is a different key`() {
        val provider = provider()
        val first = provider.getOrCreateKey()
        provider.deleteKey()

        val second = provider.getOrCreateKey()

        assertFalse(first.contentEquals(second))
    }
}
