// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import java.io.File

class DatabaseResetMarker(file: () -> File) {
    private val file by lazy(file)

    fun set() {
        file.createNewFile()
    }

    fun isSet(): Boolean = file.exists()

    fun clear() {
        file.delete()
    }
}
