package com.athaura.app

import com.athaura.app.domain.usecase.PasswordHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun `hash is self describing and verifies the same password`() {
        val hash = PasswordHasher.hash("athaura2026")
        assertTrue(hash.startsWith("pbkdf2-sha256\$600000\$"))
        assertTrue(PasswordHasher.verify("athaura2026", hash))
    }

    @Test
    fun `wrong password is rejected`() {
        val hash = PasswordHasher.hash("athaura2026")
        assertFalse(PasswordHasher.verify("athaura2027", hash))
    }

    @Test
    fun `cheap old hash is flagged for upgrade`() {
        assertTrue(PasswordHasher.needsRehash("pbkdf2-sha256\$120000\$c2FsdA\$aGFzaA"))
    }

    @Test
    fun `current hash is not flagged`() {
        assertFalse(PasswordHasher.needsRehash("pbkdf2-sha256\$600000\$c2FsdA\$aGFzaA"))
    }

    @Test
    fun `foreign format is treated as upgrade needed`() {
        assertTrue(PasswordHasher.needsRehash("md5\$whatever"))
    }
}
