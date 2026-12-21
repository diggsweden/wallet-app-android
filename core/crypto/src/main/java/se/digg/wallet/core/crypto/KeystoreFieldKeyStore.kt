// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import timber.log.Timber

class KeystoreFieldKeyStore(private val alias: String) : FieldKeyStore {

    override fun get(): SecretKey? = keyStore().getKey(alias, null) as? SecretKey

    override fun getOrCreate(): SecretKey = synchronized(lock) {
        get() ?: generate(tryStrongBox = true).also(::logSecurityLevel)
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun generate(tryStrongBox: Boolean): SecretKey = try {
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setUnlockedDeviceRequired(true)
                    .setIsStrongBoxBacked(tryStrongBox)
                    .build(),
            )
        }.generateKey()
    } catch (e: StrongBoxUnavailableException) {
        generate(tryStrongBox = false)
    }

    private fun logSecurityLevel(key: SecretKey) {
        runCatching {
            val info = SecretKeyFactory.getInstance(key.algorithm, ANDROID_KEYSTORE)
                .getKeySpec(key, KeyInfo::class.java) as KeyInfo
            Timber.i("Field key '%s' created in %s", alias, securityLevelName(info))
        }.onFailure { Timber.w(it, "Could not read the security level of field key '$alias'") }
    }

    private fun securityLevelName(info: KeyInfo): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return "unknown (needs Android 12)"
        return when (info.securityLevel) {
            KeyProperties.SECURITY_LEVEL_STRONGBOX -> "StrongBox"
            KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> "TEE"
            KeyProperties.SECURITY_LEVEL_SOFTWARE -> "software only"
            else -> "unknown security level ${info.securityLevel}"
        }
    }

    companion object {
        const val CREDENTIAL_KEY_ALIAS = "credential_key_alias"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private val lock = Any()
    }
}
