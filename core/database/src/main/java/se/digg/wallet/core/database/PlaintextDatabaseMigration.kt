// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import net.zetetic.database.sqlcipher.SQLiteDatabase

private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
private val SIDE_FILE_SUFFIXES = listOf("-wal", "-shm", "-journal")

internal fun File.isPlaintextDatabase(): Boolean {
    if (length() < SQLITE_HEADER.size) return false
    val header = ByteArray(SQLITE_HEADER.size)
    DataInputStream(inputStream()).use { it.readFully(header) }
    return header.contentEquals(SQLITE_HEADER)
}

internal fun encryptPlaintextDatabase(databaseFile: File, passphrase: ByteArray) {
    val encryptedFile = File(databaseFile.parentFile, "${databaseFile.name}-encrypted")
    encryptedFile.deleteWithSideFiles()

    val database = SQLiteDatabase.openDatabase(
        databaseFile.path,
        "",
        null,
        SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.CREATE_IF_NECESSARY,
        null,
        null,
    )
    try {
        database.execSQL(
            "ATTACH DATABASE ? AS encrypted KEY ?",
            arrayOf<Any>(encryptedFile.path, passphrase),
        )
        database.rawExecSQL("SELECT sqlcipher_export('encrypted')")
        database.execSQL("PRAGMA encrypted.user_version = ${database.version}")
        database.execSQL("DETACH DATABASE encrypted")
    } finally {
        database.close()
    }

    SIDE_FILE_SUFFIXES.forEach { File(databaseFile.path + it).delete() }
    if (!encryptedFile.renameTo(databaseFile)) {
        throw IOException("Could not replace the plain-text database with the encrypted one")
    }
}

private fun File.deleteWithSideFiles() {
    delete()
    SIDE_FILE_SUFFIXES.forEach { File(path + it).delete() }
}
