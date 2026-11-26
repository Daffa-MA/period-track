package com.athaura.app

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.athaura.app.data.auth.AuthResult
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.data.local.AccountKey
import com.athaura.app.data.local.Persistence
import com.athaura.app.data.local.athauraDataStore
import kotlinx.coroutines.runBlocking

/**
 * Test fixtures that go through the real repositories instead of faking them, so an instrumented
 * test exercises the same storage the app uses (hashed keys, per-account scoping, encryption).
 */
object TestSeed {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** Empties the phone: no accounts, no entries, no flags. */
    fun wipe() = runBlocking {
        runCatching { LocalAuthRepository.logout() }
        LocalAuthRepository.accounts().forEach { account ->
            runCatching { Persistence.purgeAccount(context, account.email) }
        }
        runCatching { context.athauraDataStore.edit { it.clear() } }
        Persistence.clearInMemory()
        Unit
    }

    /**
     * Creates an account the way the app does, then writes the two values that normally arrive
     * through the UI: the display name and the "onboarding done" flag.
     */
    fun createAccount(
        name: String,
        email: String,
        password: String,
        onboardingDone: Boolean = true
    ) = runBlocking {
        when (val result = LocalAuthRepository.register(name, email, password)) {
            is AuthResult.Success -> Unit
            is AuthResult.Failure -> error("register failed: ${result.message}")
        }
        val suffix = AccountKey.suffix(email)
        context.athauraDataStore.edit { prefs ->
            prefs[stringPreferencesKey("profile_name:$suffix")] = name
            if (onboardingDone) {
                prefs[booleanPreferencesKey("onboarding_skipped:$suffix")] = true
            }
        }
        LocalAuthRepository.logout()
        Persistence.clearInMemory()
        Unit
    }

    fun login(email: String, password: String) = runBlocking {
        when (val result = LocalAuthRepository.login(email, password)) {
            is AuthResult.Success -> Unit
            is AuthResult.Failure -> error("login failed: ${result.message}")
        }
    }
}
