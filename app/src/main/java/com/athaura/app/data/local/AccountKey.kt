package com.athaura.app.data.local

import java.security.MessageDigest

/**
 * Account suffixes for preference keys.
 *
 * Values were encrypted long ago, but key *names* still spelled the user's email address, which
 * made the data store readable to anyone who could see the file: "profile_name:someone@example.com"
 * tells an observer who uses the app and when. A truncated SHA-256 keeps keys stable per account
 * without naming the account.
 */
object AccountKey {

    /** Short, stable, non-reversible. 16 hex characters is plenty to avoid collisions here. */
    fun suffix(email: String): String {
        val normalised = email.trim().lowercase()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalised.toByteArray(Charsets.UTF_8))
        return "h" + digest.take(8).joinToString("") { byte -> "%02x".format(byte) }
    }
}
