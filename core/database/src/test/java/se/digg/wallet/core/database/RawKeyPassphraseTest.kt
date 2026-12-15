// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import org.junit.Assert.assertEquals
import org.junit.Test

class RawKeyPassphraseTest {

    @Test
    fun `a key becomes x quote followed by uppercase hex and a closing quote`() {
        val key = byteArrayOf(0x00, 0x0F, 0xA5.toByte(), 0xFF.toByte())

        val passphrase = key.toRawKeyPassphrase()

        assertEquals("x'000FA5FF'", passphrase.decodeToString())
    }

    @Test
    fun `a 32 byte key becomes a 67 byte passphrase`() {
        val passphrase = ByteArray(32).toRawKeyPassphrase()

        assertEquals(67, passphrase.size)
    }
}
