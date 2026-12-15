// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.KeyStoreSpi
import java.security.cert.Certificate
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryKeyStoreSpi(
    initialAliases: Set<String>,
    private val failingDeleteAliases: Set<String> = emptySet(),
) : KeyStoreSpi() {
    val aliasesSet = initialAliases.toMutableSet()
    val deletedAliases = mutableListOf<String>()

    override fun engineGetKey(alias: String?, password: CharArray?): Key? = null
    override fun engineGetCertificateChain(alias: String?): Array<Certificate>? = null
    override fun engineGetCertificate(alias: String?): Certificate? = null
    override fun engineGetCreationDate(alias: String?): Date? = null
    override fun engineSetKeyEntry(
        alias: String?,
        key: Key?,
        password: CharArray?,
        chain: Array<out Certificate>?,
    ) = Unit

    override fun engineSetKeyEntry(
        alias: String?,
        key: ByteArray?,
        chain: Array<out Certificate>?,
    ) = Unit

    override fun engineSetCertificateEntry(alias: String?, cert: Certificate?) = Unit

    override fun engineDeleteEntry(alias: String) {
        if (alias in failingDeleteAliases) {
            throw KeyStoreException("Simulated delete failure for $alias")
        }
        aliasesSet.remove(alias)
        deletedAliases += alias
    }

    override fun engineAliases(): Enumeration<String> = Collections.enumeration(aliasesSet.toList())
    override fun engineContainsAlias(alias: String?): Boolean = alias in aliasesSet
    override fun engineSize(): Int = aliasesSet.size
    override fun engineIsKeyEntry(alias: String?): Boolean = alias in aliasesSet
    override fun engineIsCertificateEntry(alias: String?): Boolean = false
    override fun engineGetCertificateAlias(cert: Certificate?): String? = null
    override fun engineStore(stream: OutputStream?, password: CharArray?) = Unit
    override fun engineLoad(stream: InputStream?, password: CharArray?) = Unit
}

private fun testKeyStore(spi: InMemoryKeyStoreSpi): KeyStore =
    object : KeyStore(spi, null, "Test") {}.apply { load(null, null) }

class KeystoreManagerTest {

    @Test
    fun `removeAllKeys deletes all KeyAlias entries and stored aliases`() {
        val spi = InMemoryKeyStoreSpi(
            initialAliases = setOf(
                KeyAlias.DEVICE_KEY.value,
                KeyAlias.WALLET_KEY.value,
                KeyAlias.PIN_KEY.value,
                "legacy_key_alias",
            ),
        )
        val keyStore = testKeyStore(spi)

        KeystoreManager.removeAllKeys(keyStore)

        assertTrue(spi.aliasesSet.isEmpty())
        assertEquals(
            setOf(
                KeyAlias.DEVICE_KEY.value,
                KeyAlias.WALLET_KEY.value,
                KeyAlias.PIN_KEY.value,
                "legacy_key_alias",
            ),
            spi.deletedAliases.toSet(),
        )
    }

    @Test
    fun `removeAllKeys keeps the database wrapping key`() {
        val spi = InMemoryKeyStoreSpi(
            initialAliases = setOf(KeyAlias.DEVICE_KEY.value, KeystoreWrappingKeyStore.ALIAS),
        )
        val keyStore = testKeyStore(spi)

        KeystoreManager.removeAllKeys(keyStore)

        assertEquals(setOf(KeystoreWrappingKeyStore.ALIAS), spi.aliasesSet)
    }

    @Test
    fun `removeAllKeys continues deleting remaining aliases if one deletion fails`() {
        val spi = InMemoryKeyStoreSpi(
            initialAliases = setOf(
                KeyAlias.DEVICE_KEY.value,
                KeyAlias.PIN_KEY.value,
                KeyAlias.WALLET_KEY.value,
            ),
            failingDeleteAliases = setOf(KeyAlias.DEVICE_KEY.value),
        )
        val keyStore = testKeyStore(spi)

        assertThrows(KeyStoreException::class.java) {
            KeystoreManager.removeAllKeys(keyStore)
        }

        assertEquals(setOf(KeyAlias.DEVICE_KEY.value), spi.aliasesSet)
        assertEquals(
            setOf(KeyAlias.PIN_KEY.value, KeyAlias.WALLET_KEY.value),
            spi.deletedAliases.toSet(),
        )
    }
}
