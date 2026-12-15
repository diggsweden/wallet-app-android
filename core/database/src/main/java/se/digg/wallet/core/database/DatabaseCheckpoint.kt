// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DatabaseCheckpoint @Inject constructor(private val database: AppDatabase) {
    /** Moves the write-ahead log into the database file and empties it. */
    suspend fun run() = withContext(Dispatchers.IO) {
        database.openHelper.writableDatabase
            .query("PRAGMA wal_checkpoint(TRUNCATE)")
            .use { it.moveToFirst() }
    }
}
