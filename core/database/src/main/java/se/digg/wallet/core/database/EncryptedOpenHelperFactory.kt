// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import java.io.File
import net.zetetic.database.sqlcipher.SQLiteConnection
import net.zetetic.database.sqlcipher.SQLiteDatabaseHook
import net.zetetic.database.sqlcipher.SQLiteNotADatabaseException
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import se.digg.wallet.core.crypto.DatabaseKeyLostException
import se.digg.wallet.core.crypto.DatabaseKeyProvider
import timber.log.Timber

internal class EncryptedOpenHelperFactory(
    private val keyFileName: String,
    private val resetMarker: DatabaseResetMarker,
) : SupportSQLiteOpenHelper.Factory {

    override fun create(
        configuration: SupportSQLiteOpenHelper.Configuration,
    ): SupportSQLiteOpenHelper {
        val keyProvider = lazy {
            DatabaseKeyProvider(File(configuration.context.noBackupFilesDir, keyFileName))
        }
        return DeferredOpenHelper(
            databaseName = configuration.name,
            open = { open(configuration, keyProvider.value) },
            discardUnreadable = { discard(configuration, keyProvider.value) },
        )
    }

    private fun open(
        configuration: SupportSQLiteOpenHelper.Configuration,
        keyProvider: DatabaseKeyProvider,
    ): SupportSQLiteOpenHelper {
        System.loadLibrary("sqlcipher")
        val passphrase = prepare(configuration, keyProvider)
        return SupportOpenHelperFactory(passphrase, SecureDeleteHook, false).create(configuration)
    }

    private fun prepare(
        configuration: SupportSQLiteOpenHelper.Configuration,
        keyProvider: DatabaseKeyProvider,
    ): ByteArray {
        val key = try {
            keyProvider.getOrCreateKey()
        } catch (e: DatabaseKeyLostException) {
            Timber.w(e, "Database key is lost; starting with an empty database")
            discard(configuration, keyProvider)
            keyProvider.getOrCreateKey()
        }
        val passphrase = key.toRawKeyPassphrase()
        key.fill(0)

        val databaseFile = configuration.name?.let(configuration.context::getDatabasePath)
        if (databaseFile != null && databaseFile.exists() && databaseFile.isPlaintextDatabase()) {
            encryptPlaintextDatabase(databaseFile, passphrase)
        }
        return passphrase
    }

    private fun discard(
        configuration: SupportSQLiteOpenHelper.Configuration,
        keyProvider: DatabaseKeyProvider,
    ) {
        resetMarker.set()
        configuration.name?.let(configuration.context::deleteDatabase)
        keyProvider.deleteKey()
    }
}

internal fun ByteArray.toRawKeyPassphrase(): ByteArray {
    val hexDigits = "0123456789ABCDEF"
    val passphrase = ByteArray(size * 2 + 3)
    passphrase[0] = 'x'.code.toByte()
    passphrase[1] = '\''.code.toByte()
    forEachIndexed { index, byte ->
        passphrase[2 + index * 2] = hexDigits[(byte.toInt() shr 4) and 0xF].code.toByte()
        passphrase[3 + index * 2] = hexDigits[byte.toInt() and 0xF].code.toByte()
    }
    passphrase[passphrase.size - 1] = '\''.code.toByte()
    return passphrase
}

private object SecureDeleteHook : SQLiteDatabaseHook {
    override fun preKey(connection: SQLiteConnection) = Unit

    override fun postKey(connection: SQLiteConnection) {
        connection.executeForLong("PRAGMA secure_delete = ON", null, null)
    }
}

private class DeferredOpenHelper(
    override val databaseName: String?,
    private val open: () -> SupportSQLiteOpenHelper,
    private val discardUnreadable: () -> Unit,
) : SupportSQLiteOpenHelper {
    private var delegate: SupportSQLiteOpenHelper? = null
    private var writeAheadLogging: Boolean? = null

    override val writableDatabase: SupportSQLiteDatabase
        get() = openDatabase { it.writableDatabase }

    override val readableDatabase: SupportSQLiteDatabase
        get() = openDatabase { it.readableDatabase }

    @Synchronized
    override fun setWriteAheadLoggingEnabled(enabled: Boolean) {
        writeAheadLogging = enabled
        delegate?.setWriteAheadLoggingEnabled(enabled)
    }

    @Synchronized
    override fun close() {
        delegate?.close()
    }

    private fun openDatabase(
        get: (SupportSQLiteOpenHelper) -> SupportSQLiteDatabase,
    ): SupportSQLiteDatabase {
        val helper = delegate()
        return try {
            get(helper)
        } catch (e: SQLiteNotADatabaseException) {
            Timber.w(e, "Database can't be read with its key; starting with an empty database")
            discard(helper)
            get(delegate())
        }
    }

    @Synchronized
    private fun delegate(): SupportSQLiteOpenHelper = delegate ?: open().also { helper ->
        writeAheadLogging?.let(helper::setWriteAheadLoggingEnabled)
        delegate = helper
    }

    @Synchronized
    private fun discard(helper: SupportSQLiteOpenHelper) {
        if (delegate !== helper) return
        helper.close()
        delegate = null
        discardUnreadable()
    }
}
