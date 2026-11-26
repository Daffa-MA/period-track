package com.athaura.app.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the values that would be embarrassing to read in a plaintext preferences file:
 * the account list (emails + password hashes) and the daily entries.
 *
 * The key lives in the Android Keystore and never leaves it. Values written by older builds are
 * plain text, so [decrypt] passes anything without the prefix through unchanged and the next
 * write upgrades it.
 */
object PrefCrypto {

    private const val TAG = "AthauraCrypto"
    private const val KEY_ALIAS = "athaura_prefs_v1"
    private const val PREFIX = "enc1:"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    /** True once a value is encrypted, used by tests and to avoid double encryption. */
    fun isEncrypted(value: String?): Boolean = value?.startsWith(PREFIX) == true

    fun encrypt(plain: String): String {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = cipher.iv
            val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(body, Base64.NO_WRAP)
        }.getOrElse { error ->
            // Never lose the user's entries because a keystore call failed; log loudly instead.
            Log.e(TAG, "encrypt failed, writing plain text", error)
            plain
        }
    }

    /** Returns null when the value is encrypted but cannot be opened (e.g. the key was reset). */
    fun decrypt(stored: String?): String? {
        if (stored == null) return null
        if (!isEncrypted(stored)) return stored
        return runCatching {
            val payload = stored.removePrefix(PREFIX)
            val split = payload.indexOf(':')
            if (split <= 0) return null
            val iv = Base64.decode(payload.substring(0, split), Base64.NO_WRAP)
            val body = Base64.decode(payload.substring(split + 1), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        }.getOrElse { error ->
            Log.e(TAG, "decrypt failed; the value is unreadable on this device", error)
            null
        }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
