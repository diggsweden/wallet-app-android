// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.KeyStore
import java.security.SecureRandom
import java.security.UnrecoverableKeyException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import timber.log.Timber

class DatabaseKeyLostException(cause: Throwable? = null) :
    Exception("The stored database key can no longer be decrypted", cause)

interface WrappingKeyStore {
    fun get(): SecretKey?
    fun create(): SecretKey
    fun delete()
}

class DatabaseKeyProvider(
    private val keyFile: File,
    private val wrappingKeys: WrappingKeyStore = KeystoreWrappingKeyStore,
    private val random: SecureRandom = SecureRandom(),
) {
    /** Blocking Keystore and file I/O: call it off the main thread. */
    @Synchronized
    fun getOrCreateKey(): ByteArray = if (keyFile.exists()) readKey() else createKey()

    fun hasKey(): Boolean = keyFile.exists()

    @Synchronized
    fun deleteKey() {
        keyFile.delete()
        wrappingKeys.delete()
    }

    private fun readKey(): ByteArray {
        val blob = keyFile.readBytes()
        if (blob.isEmpty()) throw DatabaseKeyLostException()
        check(blob[0] == FORMAT_VERSION) { "Unsupported database key file version ${blob[0]}" }
        if (blob.size != FILE_SIZE_BYTES) throw DatabaseKeyLostException()

        val wrappingKey = try {
            wrappingKeys.get()
        } catch (e: UnrecoverableKeyException) {
            throw DatabaseKeyLostException(e)
        } ?: throw DatabaseKeyLostException()

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                wrappingKey,
                GCMParameterSpec(TAG_SIZE_BYTES * 8, blob, VERSION_SIZE_BYTES, IV_SIZE_BYTES),
            )
            cipher.updateAAD(AAD)
            cipher.doFinal(blob, HEADER_SIZE_BYTES, blob.size - HEADER_SIZE_BYTES)
        } catch (e: KeyPermanentlyInvalidatedException) {
            throw DatabaseKeyLostException(e)
        } catch (e: AEADBadTagException) {
            throw DatabaseKeyLostException(e)
        }
    }

    private fun createKey(): ByteArray {
        val key = ByteArray(KEY_SIZE_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKeys.create())
        check(cipher.iv.size == IV_SIZE_BYTES) { "Unexpected IV size ${cipher.iv.size}" }
        cipher.updateAAD(AAD)
        writeAtomically(byteArrayOf(FORMAT_VERSION) + cipher.iv + cipher.doFinal(key))
        return key
    }

    private fun writeAtomically(bytes: ByteArray) {
        val tmp = File(keyFile.parentFile, "${keyFile.name}.tmp")
        FileOutputStream(tmp).use {
            it.write(bytes)
            it.fd.sync()
        }
        if (!tmp.renameTo(keyFile)) {
            throw IOException("Could not store the database key")
        }
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val FORMAT_VERSION: Byte = 1
        const val VERSION_SIZE_BYTES = 1
        const val IV_SIZE_BYTES = 12
        const val KEY_SIZE_BYTES = 32
        const val TAG_SIZE_BYTES = 16
        const val HEADER_SIZE_BYTES = VERSION_SIZE_BYTES + IV_SIZE_BYTES
        const val FILE_SIZE_BYTES = HEADER_SIZE_BYTES + KEY_SIZE_BYTES + TAG_SIZE_BYTES
        val AAD = "se.digg.wallet/app-db/v1".toByteArray()
    }
}

object KeystoreWrappingKeyStore : WrappingKeyStore {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    internal const val ALIAS = "database_key_alias"

    override fun get(): SecretKey? = keyStore().getKey(ALIAS, null) as? SecretKey

    override fun create(): SecretKey = generate(tryStrongBox = true).also(::logSecurityLevel)

    override fun delete() {
        val keyStore = keyStore()
        if (keyStore.containsAlias(ALIAS)) {
            keyStore.deleteEntry(ALIAS)
        }
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun generate(tryStrongBox: Boolean): SecretKey = try {
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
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
            Timber.i("Database wrapping key created in %s", securityLevelName(info))
        }.onFailure { Timber.w(it, "Could not read the database wrapping key's security level") }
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
}
