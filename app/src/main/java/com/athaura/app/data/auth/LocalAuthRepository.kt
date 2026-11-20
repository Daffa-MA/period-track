package com.athaura.app.data.auth

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.athauraDataStore
import com.athaura.app.domain.usecase.PasswordHasher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class AuthUser(
    val name: String,
    val email: String,
    val createdAt: LocalDate
)

sealed interface AuthResult {
    data class Success(val user: AuthUser) : AuthResult
    data class Failure(val message: String) : AuthResult
}

/**
 * Account boundary. Today only [LocalAuthRepository] exists: one account per device,
 * hashed password on disk. A server-backed implementation can replace it later without
 * touching the screens, which is why the interface is here from the start.
 */
interface AuthRepository {
    val session: StateFlow<AuthUser?>

    suspend fun register(name: String, email: String, password: String): AuthResult
    suspend fun login(email: String, password: String): AuthResult
    suspend fun logout()
    suspend fun hasAccount(): Boolean
    suspend fun resetLocalAccount()
}

object LocalAuthRepository : AuthRepository {

    private object Keys {
        val email = stringPreferencesKey("account_email")
        val name = stringPreferencesKey("account_name")
        val hash = stringPreferencesKey("account_password_hash")
        val created = stringPreferencesKey("account_created_epoch_day")
        val signedIn = booleanPreferencesKey("account_signed_in")
    }

    private val _session = MutableStateFlow<AuthUser?>(null)
    override val session: StateFlow<AuthUser?> = _session.asStateFlow()

    /** Runs before the first frame so a signed-in user never sees the welcome screen flash. */
    suspend fun restore(context: Context): Boolean {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return false
        val email = prefs[Keys.email] ?: return false
        val name = prefs[Keys.name] ?: "Guest"
        val createdAt = prefs[Keys.created]?.toLongOrNull()?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        val user = AuthUser(name = name, email = email, createdAt = createdAt)
        if (prefs[Keys.signedIn] == true) {
            _session.value = user
            return true
        }
        return false
    }

    override suspend fun hasAccount(): Boolean =
        runCatching { context().athauraDataStore.data.first()[Keys.email] != null }.getOrDefault(false)

    override suspend fun register(name: String, email: String, password: String): AuthResult {
        val ctx = context()
        val cleanEmail = email.trim().lowercase()
        val existing = ctx.athauraDataStore.data.first()[Keys.email]
        if (existing != null) {
            return AuthResult.Failure("This device already has an account. Log in instead.")
        }

        val createdAt = LocalDate.now()
        val hash = PasswordHasher.hash(password)
        ctx.athauraDataStore.edit { prefs ->
            prefs[Keys.email] = cleanEmail
            prefs[Keys.name] = name.trim()
            prefs[Keys.hash] = hash
            prefs[Keys.created] = createdAt.toEpochDay().toString()
            prefs[Keys.signedIn] = true
        }
        LocalProfileStore.setDisplayName(name.trim())
        val user = AuthUser(name.trim(), cleanEmail, createdAt)
        _session.value = user
        return AuthResult.Success(user)
    }

    override suspend fun login(email: String, password: String): AuthResult {
        val ctx = context()
        val prefs = ctx.athauraDataStore.data.first()
        val storedEmail = prefs[Keys.email]
            ?: return AuthResult.Failure("No account on this device yet. Create one first.")
        val storedHash = prefs[Keys.hash]
            ?: return AuthResult.Failure("No account on this device yet. Create one first.")

        // Same message for unknown email and wrong password on purpose: the device must not
        // reveal which one was wrong.
        if (email.trim().lowercase() != storedEmail || !PasswordHasher.verify(password, storedHash)) {
            return AuthResult.Failure("Email or password is incorrect.")
        }

        ctx.athauraDataStore.edit { it[Keys.signedIn] = true }
        val user = AuthUser(
            name = prefs[Keys.name] ?: "Guest",
            email = storedEmail,
            createdAt = prefs[Keys.created]?.toLongOrNull()?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        )
        _session.value = user
        return AuthResult.Success(user)
    }

    override suspend fun logout() {
        runCatching { context().athauraDataStore.edit { it[Keys.signedIn] = false } }
        _session.value = null
    }

    /** Forgot password: local accounts cannot be recovered, so this wipes the account only. */
    override suspend fun resetLocalAccount() {
        runCatching {
            context().athauraDataStore.edit { prefs ->
                prefs.remove(Keys.email)
                prefs.remove(Keys.name)
                prefs.remove(Keys.hash)
                prefs.remove(Keys.created)
                prefs[Keys.signedIn] = false
            }
        }
        _session.value = null
    }

    private lateinit var appContext: Context

    fun attach(context: Context) {
        appContext = context.applicationContext
    }

    private fun context(): Context = appContext
}
