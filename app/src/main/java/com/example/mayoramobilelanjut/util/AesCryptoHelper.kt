package com.example.mayoramobilelanjut.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Enkripsi & Dekripsi AES-256-CBC untuk data sensitif database (master & transaksi).
 * Kompatibel 100% dengan backend Laravel App\Support\AesCrypto.php.
 * Format ciphertext: "ENC_AES::" + Base64(16-byte-IV || raw-ciphertext)
 */
object AesCryptoHelper {

    const val PREFIX = "ENC_AES::"
    private const val TRANSFORMATION = "AES/CBC/PKCS5Padding"
    private const val DEFAULT_SECRET = "MayoraPML2026SecureAES256Key!#99"

    private fun derivedKeyBytes(secret: String = DEFAULT_SECRET): ByteArray {
        return MessageDigest.getInstance("SHA-256").digest(secret.toByteArray(Charsets.UTF_8))
    }

    fun encrypt(plaintext: String?, secret: String = DEFAULT_SECRET): String? {
        if (plaintext.isNullOrEmpty()) return plaintext
        if (plaintext.startsWith(PREFIX)) return plaintext

        return try {
            val iv = ByteArray(16)
            SecureRandom().nextBytes(iv)
            val keySpec = SecretKeySpec(derivedKeyBytes(secret), "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, IvParameterSpec(iv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            plaintext
        }
    }

    fun decrypt(ciphertext: String?, secret: String = DEFAULT_SECRET): String? {
        if (ciphertext.isNullOrEmpty() || !ciphertext.startsWith(PREFIX)) return ciphertext

        return try {
            val rawB64 = ciphertext.removePrefix(PREFIX)
            val combined = Base64.decode(rawB64, Base64.DEFAULT)
            if (combined.size <= 16) return ciphertext
            val iv = combined.copyOfRange(0, 16)
            val encrypted = combined.copyOfRange(16, combined.size)
            val keySpec = SecretKeySpec(derivedKeyBytes(secret), "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            ciphertext
        }
    }

    fun isEncrypted(value: String?): Boolean = value?.startsWith(PREFIX) == true
}
