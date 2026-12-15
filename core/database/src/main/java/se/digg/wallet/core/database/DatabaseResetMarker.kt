// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import android.content.Context
import java.io.File

class DatabaseResetMarker(context: Context, fileName: String) {
    private val file by lazy { File(context.noBackupFilesDir, fileName) }

    fun set() {
        file.createNewFile()
    }

    fun isSet(): Boolean = file.exists()

    fun clear() {
        file.delete()
    }
}
