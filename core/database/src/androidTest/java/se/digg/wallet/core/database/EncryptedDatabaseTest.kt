// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import se.digg.wallet.core.crypto.KeystoreWrappingKeyStore

private const val DATABASE = "app-db"
private const val STORED_TEXT = "plaintext-canary-7f3a"

private fun ByteArray.containsSequence(other: ByteArray): Boolean =
    (0..size - other.size).any { start -> other.indices.all { this[start + it] == other[it] } }

@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val resetMarker = DatabaseModule.provideDatabaseResetMarker(context)
    private val openDatabases = mutableListOf<AppDatabase>()

    private val databaseFile get() = context.getDatabasePath(DATABASE)
    private val walFile get() = File(databaseFile.path + "-wal")
    private val keyFile get() = File(context.noBackupFilesDir, "$DATABASE.key")

    private fun user(accountId: String = STORED_TEXT) =
        User(accountId = accountId, credentials = emptyList(), backendGeneration = 1)

    private fun openDatabase(): AppDatabase =
        DatabaseModule.provideDatabase(context, resetMarker).also(openDatabases::add)

    private fun closeDatabases() {
        openDatabases.forEach { it.close() }
        openDatabases.clear()
    }

    private fun storeUserAndClose(accountId: String = STORED_TEXT) = runBlocking {
        openDatabase().userDao().upsert(user(accountId))
        closeDatabases()
    }

    private fun storeUserInPlainTextDatabase(accountId: String) = runBlocking {
        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE).build().apply {
            userDao().upsert(user(accountId))
            close()
        }
    }

    @Before
    @After
    fun removeDatabaseAndKeys() {
        closeDatabases()
        context.deleteDatabase(DATABASE)
        keyFile.delete()
        resetMarker.clear()
        KeystoreWrappingKeyStore.delete()
    }

    @Test
    fun data_written_to_the_database_can_be_read_after_it_is_reopened() = runBlocking {
        storeUserAndClose(accountId = "account-reopen")

        val user = openDatabase().userDao().get()

        assertEquals("account-reopen", user?.accountId)
    }

    @Test
    fun the_database_file_is_not_a_plain_text_sqlite_file() {
        storeUserAndClose()

        assertFalse(databaseFile.isPlaintextDatabase())
    }

    @Test
    fun stored_text_cannot_be_found_in_the_database_or_its_write_ahead_log() = runBlocking {
        openDatabase().userDao().upsert(user())

        val bytesOnDisk = listOf(databaseFile, walFile)
            .filter(File::exists)
            .fold(ByteArray(0)) { bytes, file -> bytes + file.readBytes() }

        assertFalse(bytesOnDisk.containsSequence(STORED_TEXT.toByteArray()))
    }

    @Test
    fun secure_delete_is_on_for_the_database_connection() {
        val database = openDatabase()

        val secureDelete = database.openHelper.writableDatabase
            .query("PRAGMA secure_delete")
            .use { cursor -> cursor.moveToFirst().let { cursor.getInt(0) } }

        assertEquals(1, secureDelete)
    }

    @Test
    fun the_write_ahead_log_is_empty_after_a_checkpoint() = runBlocking {
        val database = openDatabase()
        database.userDao().upsert(user())
        assumeTrue(walFile.length() > 0)

        DatabaseCheckpoint(database).run()

        assertEquals(0L, walFile.length())
    }

    @Test
    fun a_database_whose_key_file_is_gone_starts_empty() = runBlocking {
        storeUserAndClose()
        keyFile.delete()

        val user = openDatabase().userDao().get()

        assertNull(user)
    }

    @Test
    fun a_database_whose_key_file_is_gone_leaves_the_reset_marker() = runBlocking {
        storeUserAndClose()
        keyFile.delete()

        openDatabase().userDao().get()

        assertTrue(resetMarker.isSet())
    }

    @Test
    fun a_database_whose_wrapping_key_is_gone_starts_empty() = runBlocking {
        storeUserAndClose()
        KeystoreWrappingKeyStore.delete()

        val user = openDatabase().userDao().get()

        assertNull(user)
    }

    @Test
    fun a_database_whose_wrapping_key_is_gone_leaves_the_reset_marker() = runBlocking {
        storeUserAndClose()
        KeystoreWrappingKeyStore.delete()

        openDatabase().userDao().get()

        assertTrue(resetMarker.isSet())
    }

    @Test
    fun a_database_that_opens_normally_leaves_no_reset_marker() = runBlocking {
        storeUserAndClose()

        openDatabase().userDao().get()

        assertFalse(resetMarker.isSet())
    }

    @Test
    fun a_plain_text_database_keeps_its_data_when_it_is_encrypted() = runBlocking {
        storeUserInPlainTextDatabase(accountId = "account-plain")

        val user = openDatabase().userDao().get()

        assertEquals("account-plain", user?.accountId)
    }

    @Test
    fun a_plain_text_database_is_encrypted_when_it_is_first_opened() = runBlocking {
        storeUserInPlainTextDatabase(accountId = "account-plain")

        openDatabase().userDao().get()

        assertFalse(databaseFile.isPlaintextDatabase())
    }

    @Test
    fun a_plain_text_database_is_not_treated_as_a_lost_key() = runBlocking {
        storeUserInPlainTextDatabase(accountId = "account-plain")

        openDatabase().userDao().get()

        assertFalse(resetMarker.isSet())
    }
}
