package com.athaura.app.domain.usecase

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Passwords are never stored, only a PBKDF2-HMAC-SHA256 hash with a per-user random salt.
 * Cost is tuned so a single check stays under ~150ms on a mid-range phone while making
 * offline guessing expensive. The hash format is self-describing so the cost can be raised later:
 * `pbkdf2-sha256$<iterations>$<saltB64>$<hashB64>`.
 */
object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 600_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val PREFIX = "pbkdf2-sha256"

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val derived = derive(password, salt, ITERATIONS)
        return "$PREFIX\$$ITERATIONS\$${encode(salt)}\$${encode(derived)}"
    }

    /**
     * True when an old hash used a cheaper cost than we use today. The caller rehashes after a
     * successful login, so raising the cost upgrades accounts without asking for the password.
     */
    fun needsRehash(stored: String): Boolean {
        val parts = stored.split('$')
        if (parts.size != 4 || parts[0] != PREFIX) return true
        val iterations = parts[1].toIntOrNull() ?: return true
        return iterations < ITERATIONS
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split('$')
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { decode(parts[3]) }.getOrNull() ?: return false
        val actual = derive(password, salt, iterations)
        // Constant-time comparison so a wrong password cannot be timed byte by byte.
        return MessageDigest.isEqual(expected, actual)
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray): String =
        Base64.getEncoder().withoutPadding().encodeToString(bytes)

    private fun decode(value: String): ByteArray = Base64.getDecoder().decode(value)
}
