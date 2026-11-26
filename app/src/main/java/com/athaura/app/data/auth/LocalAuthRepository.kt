package com.athaura.app.data.auth

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.Persistence
import com.athaura.app.data.local.PrefCrypto
import com.athaura.app.data.local.athauraDataStore
import com.athaura.app.domain.usecase.PasswordHasher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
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
 * Account boundary. Today only [LocalAuthRepository] exists: local accounts, hashed passwords on
 * disk, entries kept per account. A server-backed implementation can replace it later without
 * touching the screens, which is why the interface is here from the start.
 */
interface AuthRepository {
    val session: StateFlow<AuthUser?>

    suspend fun register(name: String, email: String, password: String): AuthResult
    suspend fun login(email: String, password: String): AuthResult
    suspend fun logout()
    suspend fun hasAccount(): Boolean

    /** Every account that lives on this phone, newest last. */
    suspend fun accounts(): List<AuthUser>

    /** Opens an existing account by email; the password is already verified by [login]. */
    suspend fun switchTo(email: String): AuthResult

    /**
     * Verifies the current password before replacing it. Returns an error message on failure,
     * or null when the password was changed.
     */
    suspend fun changePassword(current: String, new: String): String?

    /** Returns true only when the account is verifiably gone from disk. */
    suspend fun resetLocalAccount(deleteLogs: Boolean): Boolean
}

object LocalAuthRepository : AuthRepository {

    private object Keys {
        /** JSON array of {email, name, hash, created}; one entry per account on this phone. */
        val accounts = stringPreferencesKey("accounts_json")
        val activeEmail = stringPreferencesKey("active_account_email")
        val signedIn = booleanPreferencesKey("account_signed_in")
        val loginFails = intPreferencesKey("login_fail_count")
        val loginLockedUntil = longPreferencesKey("login_locked_until_millis")

        // Single-account keys from earlier builds; migrated into [accounts] once.
        val legacyEmail = stringPreferencesKey("account_email")
        val legacyName = stringPreferencesKey("account_name")
        val legacyHash = stringPreferencesKey("account_password_hash")
        val legacyCreated = stringPreferencesKey("account_created_epoch_day")
    }

    /** Wrong passwords allowed before the cooldown kicks in. */
    private const val MAX_LOGIN_ATTEMPTS = 5
    private const val LOGIN_COOLDOWN_MS = 60_000L

    private val _session = MutableStateFlow<AuthUser?>(null)
    override val session: StateFlow<AuthUser?> = _session.asStateFlow()

    /** Runs before the first frame so a signed-in user never sees the welcome screen flash. */
    suspend fun restore(context: Context): String? {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return null
        val records = readRecords(context, prefs)
        // Values written before encryption existed are upgraded once, here, on the first start.
        if (records.isNotEmpty() && prefs[Keys.accounts]?.let { !PrefCrypto.isEncrypted(it) } == true) {
            runCatching {
                context.athauraDataStore.edit { store ->
                    store[Keys.accounts] = PrefCrypto.encrypt(encodeRecords(records))
                    store[Keys.activeEmail]?.let { store[Keys.activeEmail] = PrefCrypto.encrypt(it) }
                }
            }
        }
        val activeEmail = PrefCrypto.decrypt(prefs[Keys.activeEmail])
            ?: return if (records.isEmpty()) null else null
        if (prefs[Keys.signedIn] != true) return null
        val record = records.firstOrNull { it.email == activeEmail } ?: return null
        val user = record.toUser()
        _session.value = user
        return user.email
    }

    override suspend fun hasAccount(): Boolean =
        runCatching { accounts().isNotEmpty() }.getOrDefault(false)

    override suspend fun accounts(): List<AuthUser> {
        val ctx = context()
        val prefs = runCatching { ctx.athauraDataStore.data.first() }.getOrNull() ?: return emptyList()
        return readRecords(ctx, prefs).map { it.toUser() }
    }

    override suspend fun register(name: String, email: String, password: String): AuthResult {
        val ctx = context()
        val cleanEmail = email.trim().lowercase()
        val prefs = ctx.athauraDataStore.data.first()
        val records = readRecords(ctx, prefs)

        if (records.any { it.email == cleanEmail }) {
            return AuthResult.Failure("That email already has an account on this phone. Log in instead.")
        }

        val createdAt = LocalDate.now()
        val record = PasswordRecord(
            email = cleanEmail,
            name = name.trim(),
            hash = PasswordHasher.hash(password),
            createdEpochDay = createdAt.toEpochDay()
        )
        writeRecords(
            ctx,
            records + record,
            activeEmail = cleanEmail,
            signedIn = true,
            clearLoginCounters = true
        )

        // Load the (probably empty) slot for this account first, then stamp the name on top.
        Persistence.detach()
        Persistence.hydrate(ctx, cleanEmail)
        LocalProfileStore.setDisplayName(name.trim())
        val user = record.toUser()
        _session.value = user
        return AuthResult.Success(user)
    }

    override suspend fun login(email: String, password: String): AuthResult {
        val ctx = context()
        val prefs = ctx.athauraDataStore.data.first()

        val lockedUntil = prefs[Keys.loginLockedUntil] ?: 0L
        val now = System.currentTimeMillis()
        if (now < lockedUntil) {
            val seconds = ((lockedUntil - now) / 1000L) + 1
            return AuthResult.Failure("Too many attempts. Try again in ${seconds}s.")
        }

        val records = readRecords(ctx, prefs)
        if (records.isEmpty()) {
            return AuthResult.Failure("No account on this phone yet. Create one first.")
        }

        val cleanEmail = email.trim().lowercase()
        val record = records.firstOrNull { it.email == cleanEmail }

        // Same message for unknown email and wrong password on purpose: the screen must not
        // reveal which one was wrong. Only the attempt counter distinguishes them.
        if (record != null && record.provider == "google" && record.hash.isBlank()) {
            return AuthResult.Failure("This account signs in with Google. Use the Google button above.")
        }
        val matches = record != null && PasswordHasher.verify(password, record.hash)
        if (!matches) {
            registerFailedAttempt(ctx, prefs, now)
            return AuthResult.Failure("Email or password is incorrect.")
        }

        // Cost was raised to 600k iterations: upgrade the stored hash while we still have the
        // password in hand, so old accounts get stronger without a reset.
        if (PasswordHasher.needsRehash(record!!.hash)) {
            val upgraded = records.map {
                if (it.email == record.email) it.copy(hash = PasswordHasher.hash(password)) else it
            }
            writeRecords(ctx, upgraded, activeEmail = record.email, signedIn = true, clearLoginCounters = true)
        } else {
            writeRecords(ctx, records, activeEmail = record.email, signedIn = true, clearLoginCounters = true)
        }
        Persistence.detach()
        Persistence.hydrate(ctx, record.email)
        val user = record.toUser()
        _session.value = user
        return AuthResult.Success(user)
    }

    /**
     * Called after Firebase has already authenticated the user with Google. Creates a local
     * profile for that email the first time, so the rest of the app keeps working per account.
     * These records carry no local password, which is why [login] refuses them.
     */
    suspend fun signInWithGoogle(email: String, name: String): AuthResult {
        val ctx = context()
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return AuthResult.Failure("Google did not return an email address.")
        val prefs = ctx.athauraDataStore.data.first()
        val records = readRecords(ctx, prefs)
        val existing = records.firstOrNull { it.email == cleanEmail }
        val updated = if (existing == null) {
            records + PasswordRecord(
                email = cleanEmail,
                name = name.trim().ifBlank { cleanEmail.substringBefore('@') },
                hash = "",
                createdEpochDay = LocalDate.now().toEpochDay(),
                provider = "google"
            )
        } else {
            records.map { if (it.email == cleanEmail) it.copy(provider = "google") else it }
        }
        writeRecords(ctx, updated, activeEmail = cleanEmail, signedIn = true, clearLoginCounters = true)
        Persistence.detach()
        Persistence.hydrate(ctx, cleanEmail)
        // A brand-new Google account has no saved profile name yet: use the Google one instead of
        // showing "Guest" until the user renames themselves.
        if (LocalProfileStore.profile.value.displayName.isBlank() ||
            LocalProfileStore.profile.value.displayName == "Guest"
        ) {
            val googleName = name.trim().ifBlank { cleanEmail.substringBefore('@') }
            LocalProfileStore.setDisplayName(googleName)
        }
        val user = updated.first { it.email == cleanEmail }.toUser()
        _session.value = user
        return AuthResult.Success(user)
    }

    /**
     * Opens an account that is already on this phone. Used by the account list; the password
     * is not asked for again because the device is the account boundary, exactly as before.
     * Any signed-in session is replaced.
     */
    override suspend fun switchTo(email: String): AuthResult {
        val ctx = context()
        val prefs = ctx.athauraDataStore.data.first()
        val records = readRecords(ctx, prefs)
        val record = records.firstOrNull { it.email == email.trim().lowercase() }
            ?: return AuthResult.Failure("That account is not on this phone any more.")

        writeRecords(
            ctx,
            records,
            activeEmail = record.email,
            signedIn = true,
            clearLoginCounters = true
        )
        Persistence.detach()
        Persistence.hydrate(ctx, record.email)
        val user = record.toUser()
        _session.value = user
        return AuthResult.Success(user)
    }

    override suspend fun logout() {
        runCatching { context().athauraDataStore.edit { it[Keys.signedIn] = false } }
            .onFailure { Log.e(TAG, "logout: failed to clear the signed-in flag", it) }
        // Google in this app exists only for the cloud copy, so logging out of the phone ends the
        // cloud session too: no leftover account keeps pushing in the background.
        runCatching { com.athaura.app.data.cloud.CloudSync.signOut() }
        // Drop the previous account's data out of memory so it cannot flash on the next login.
        Persistence.detach()
        _session.value = null
    }

    override suspend fun changePassword(current: String, new: String): String? {
        val ctx = context()
        val prefs = ctx.athauraDataStore.data.first()
        val activeEmail = PrefCrypto.decrypt(prefs[Keys.activeEmail]) ?: _session.value?.email
            ?: return "No account on this device yet."
        val records = readRecords(ctx, prefs)
        val record = records.firstOrNull { it.email == activeEmail }
            ?: return "No account on this device yet."

        if (record.provider == "google" && record.hash.isBlank()) {
            return "This account signs in with Google, so it has no local password."
        }
        if (!PasswordHasher.verify(current, record.hash)) {
            return "That current password is not right."
        }
        if (new.length < 8 || !new.any { it.isLetter() } || !new.any { it.isDigit() }) {
            return "Use at least 8 characters with letters and numbers."
        }
        if (new == current) return "The new password matches the old one."

        val updated = records.map {
            if (it.email == activeEmail) it.copy(hash = PasswordHasher.hash(new)) else it
        }
        writeRecords(ctx, updated, activeEmail, signedIn = true, clearLoginCounters = false)
        return null
    }

    /** Forgot password: local accounts cannot be recovered, so this wipes the active account. */
    override suspend fun resetLocalAccount(deleteLogs: Boolean): Boolean {
        val ctx = context()
        val email = _session.value?.email
            ?: runCatching { ctx.athauraDataStore.data.first()[Keys.activeEmail] }.getOrNull()

        // Two attempts: a single dropped write used to leave the account behind while the
        // screen had already moved on, and the next sign-up was then rejected.
        var cleared = false
        repeat(2) {
            if (cleared) return@repeat
            runCatching {
                ctx.athauraDataStore.edit { prefs ->
                    val records = decodeRecords(PrefCrypto.decrypt(prefs[Keys.accounts]))
                    val remaining = records.filterNot { it.email == email }
                    prefs[Keys.accounts] = PrefCrypto.encrypt(encodeRecords(remaining))
                    prefs.remove(Keys.activeEmail)
                    prefs.remove(Keys.loginFails)
                    prefs.remove(Keys.loginLockedUntil)
                    prefs[Keys.signedIn] = false
                }
            }.onFailure { Log.e(TAG, "resetLocalAccount failed", it) }
            // Read back instead of trusting the edit: reporting success while the account is
            // still on disk would leave a form that refuses the next sign-up.
            cleared = runCatching {
                val prefs = ctx.athauraDataStore.data.first()
                decodeRecords(PrefCrypto.decrypt(prefs[Keys.accounts])).none { it.email == email }
            }.getOrDefault(false)
        }

        if (deleteLogs && email != null) Persistence.purgeAccount(ctx, email)

        if (!cleared) {
            Log.e(TAG, "resetLocalAccount: account survived the delete (email=$email)")
            return false
        }
        Persistence.detach()
        _session.value = null
        return true
    }

    // region storage helpers

    private data class PasswordRecord(
        val email: String,
        val name: String,
        val hash: String,
        val createdEpochDay: Long,
        /** "local" for password accounts, "google" when the identity comes from Google. */
        val provider: String = "local"
    ) {
        fun toUser() = AuthUser(name, email, LocalDate.ofEpochDay(createdEpochDay))
    }

    /**
     * Reads the account list, migrating the single-account keys from earlier builds the first
     * time it runs. Returns an empty list when nothing is stored yet.
     */
    private suspend fun readRecords(
        context: Context,
        prefs: androidx.datastore.preferences.core.Preferences
    ): List<PasswordRecord> {
        val stored = decodeRecords(PrefCrypto.decrypt(prefs[Keys.accounts]))
        if (stored.isNotEmpty()) return stored

        val legacyEmail = prefs[Keys.legacyEmail] ?: return emptyList()
        val legacyHash = prefs[Keys.legacyHash] ?: return emptyList()
        val migrated = PasswordRecord(
            email = legacyEmail,
            name = prefs[Keys.legacyName] ?: "Guest",
            hash = legacyHash,
            createdEpochDay = prefs[Keys.legacyCreated]?.toLongOrNull() ?: LocalDate.now().toEpochDay()
        )
        writeRecords(
            context,
            listOf(migrated),
            activeEmail = legacyEmail,
            signedIn = prefs[Keys.signedIn] == true,
            clearLoginCounters = false
        )
        return listOf(migrated)
    }

    private suspend fun writeRecords(
        context: Context,
        records: List<PasswordRecord>,
        activeEmail: String?,
        signedIn: Boolean,
        clearLoginCounters: Boolean
    ) {
        context.athauraDataStore.edit { prefs ->
            prefs[Keys.accounts] = PrefCrypto.encrypt(encodeRecords(records))
            if (activeEmail != null) {
                prefs[Keys.activeEmail] = PrefCrypto.encrypt(activeEmail)
            } else {
                prefs.remove(Keys.activeEmail)
            }
            prefs[Keys.signedIn] = signedIn
            if (clearLoginCounters) {
                prefs.remove(Keys.loginFails)
                prefs.remove(Keys.loginLockedUntil)
            }
            // The legacy keys are useless once the list exists.
            prefs.remove(Keys.legacyEmail)
            prefs.remove(Keys.legacyName)
            prefs.remove(Keys.legacyHash)
            prefs.remove(Keys.legacyCreated)
        }
    }

    private fun decodeRecords(raw: String?): List<PasswordRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val email = item.optString("email").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val provider = item.optString("provider").takeIf { it.isNotBlank() } ?: "local"
                val hash = item.optString("hash")
                if (provider == "local" && hash.isBlank()) return@mapNotNull null
                PasswordRecord(
                    email = email,
                    name = item.optString("name").takeIf { it.isNotBlank() } ?: "Guest",
                    hash = hash,
                    createdEpochDay = item.optLong("created"),
                    provider = provider
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRecords(records: List<PasswordRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("email", record.email)
                    put("name", record.name)
                    put("hash", record.hash)
                    put("created", record.createdEpochDay)
                    put("provider", record.provider)
                }
            )
        }
        return array.toString()
    }

    private suspend fun registerFailedAttempt(
        context: Context,
        prefs: androidx.datastore.preferences.core.Preferences,
        now: Long
    ) {
        val fails = (prefs[Keys.loginFails] ?: 0) + 1
        val reachedLimit = fails >= MAX_LOGIN_ATTEMPTS
        context.athauraDataStore.edit { edit ->
            if (reachedLimit) {
                edit[Keys.loginFails] = 0
                edit[Keys.loginLockedUntil] = now + LOGIN_COOLDOWN_MS
            } else {
                edit[Keys.loginFails] = fails
                edit.remove(Keys.loginLockedUntil)
            }
        }
    }

    // endregion

    private const val TAG = "AthauraAuth"

    private lateinit var appContext: Context

    fun attach(context: Context) {
        appContext = context.applicationContext
    }

    private fun context(): Context = appContext
}
