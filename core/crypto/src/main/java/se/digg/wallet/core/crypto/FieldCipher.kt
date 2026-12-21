// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.crypto

import android.security.keystore.KeyPermanentlyInvalidatedException
import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FieldDecryptionException(cause: Throwable? = null) :
    Exception("An encrypted field can no longer be decrypted", cause)

interface FieldKeyStore {
    fun get(): SecretKey?
    fun getOrCreate(): SecretKey
}

class FieldCipher(private val keys: FieldKeyStore) {

    fun isEncrypted(value: String): Boolean = value.startsWith(ENCRYPTED_PREFIX)

    suspend fun encrypt(plaintext: String, associatedData: String): String =
        withContext(Dispatchers.IO) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keys.getOrCreate())
            check(cipher.iv.size == IV_SIZE_BYTES) { "Unexpected IV size ${cipher.iv.size}" }
            cipher.updateAAD(associatedData.toByteArray())
            val sealed = cipher.iv + cipher.doFinal(plaintext.toByteArray())
            V1_PREFIX + Base64.getEncoder().encodeToString(sealed)
        }

    suspend fun decrypt(value: String, associatedData: String): String =
        withContext(Dispatchers.IO) {
            check(value.startsWith(V1_PREFIX)) { "Unsupported encrypted field format" }
            val sealed = decode(value.removePrefix(V1_PREFIX))
            val key = try {
                keys.get()
            } catch (e: UnrecoverableKeyException) {
                throw FieldDecryptionException(e)
            } ?: throw FieldDecryptionException()

            try {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_SIZE_BYTES * 8, sealed, 0, IV_SIZE_BYTES),
                )
                cipher.updateAAD(associatedData.toByteArray())
                String(cipher.doFinal(sealed, IV_SIZE_BYTES, sealed.size - IV_SIZE_BYTES))
            } catch (e: KeyPermanentlyInvalidatedException) {
                throw FieldDecryptionException(e)
            } catch (e: AEADBadTagException) {
                throw FieldDecryptionException(e)
            }
        }

    private fun decode(encoded: String): ByteArray {
        val sealed = try {
            Base64.getDecoder().decode(encoded)
        } catch (e: IllegalArgumentException) {
            throw FieldDecryptionException(e)
        }
        if (sealed.size < IV_SIZE_BYTES + TAG_SIZE_BYTES) throw FieldDecryptionException()
        return sealed
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val ENCRYPTED_PREFIX = "enc:"
        const val V1_PREFIX = "enc:v1:"
        const val IV_SIZE_BYTES = 12
        const val TAG_SIZE_BYTES = 16
    }
}
