// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlaintextDatabaseDetectionTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun fileWith(bytes: ByteArray): File = folder.newFile().apply { writeBytes(bytes) }

    @Test
    fun `a file with the SQLite header is a plain-text database`() {
        val file = fileWith("SQLite format 3\u0000".toByteArray() + ByteArray(4080))

        assertTrue(file.isPlaintextDatabase())
    }

    @Test
    fun `a file that starts with random bytes is not a plain-text database`() {
        val file = fileWith(ByteArray(4096) { (it * 31 + 7).toByte() })

        assertFalse(file.isPlaintextDatabase())
    }

    @Test
    fun `a file shorter than the SQLite header is not a plain-text database`() {
        val file = fileWith("SQLite".toByteArray())

        assertFalse(file.isPlaintextDatabase())
    }
}
