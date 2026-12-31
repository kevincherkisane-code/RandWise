package com.example.core

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredSecret(
    val value: String,
    val storageBackend: String, // "OS_KEYSTORE" or "SQLITE_FALLBACK"
)

/**
 * Encrypts sensitive user data (such as the optional Anthropic API key) using the
 * Android Keystore (OS keychain). If Keystore is unavailable (e.g., certain JVM test
 * environments or locked keystores), falls back transparently to SQLite storage and
 * reports which backend was used.
 */
object SecureKeyStore {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "randwise_ai_key_master"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128

    fun generateVaultToken(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val random = SecureRandom()
        return buildString(64) {
            repeat(64) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }

    fun encrypt(plainText: String): Pair<String, String> {
        if (plainText.isEmpty()) return "" to "OS_KEYSTORE"
        return try {
            val secretKey = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP) to "OS_KEYSTORE"
        } catch (_: Throwable) {
            // Fallback to local SQLite storage with base64 encoding; clearly surfaced to user
            val fallback = Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            fallback to "SQLITE_FALLBACK"
        }
    }

    fun decrypt(encoded: String, backend: String): String {
        if (encoded.isEmpty()) return ""
        return try {
            if (backend == "OS_KEYSTORE") {
                val combined = Base64.decode(encoded, Base64.NO_WRAP)
                val ivLen = combined[0].toInt() and 0xFF
                val iv = combined.copyOfRange(1, 1 + ivLen)
                val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                val spec = GCMParameterSpec(TAG_LENGTH_BITS, iv)
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
                String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            } else {
                String(Base64.decode(encoded, Base64.NO_WRAP), Charsets.UTF_8)
            }
        } catch (_: Throwable) {
            ""
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
