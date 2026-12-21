// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class FakeFieldKeyStore : FieldKeyStore {
    var key: SecretKey? = null

    override fun get(): SecretKey? = key

    override fun getOrCreate(): SecretKey = key ?: KeyGenerator.getInstance("AES")
        .apply { init(256) }
        .generateKey()
        .also { key = it }
}
