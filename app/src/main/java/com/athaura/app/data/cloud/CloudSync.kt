package com.athaura.app.data.cloud

import android.content.Context
import android.util.Log
import com.athaura.app.data.education.EducationStore
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.Persistence
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.domain.model.DailyTracking
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

data class CloudState(
    val signedInEmail: String? = null,
    val busy: Boolean = false,
    val lastSyncMillis: Long? = null,
    /** When the last push or restore failed, so the phone can say so without a dialog. */
    val lastFailureMillis: Long? = null,
    val error: String? = null
)

/**
 * Optional cloud backup with no screen of its own. Local storage stays the source of truth:
 * nothing leaves the phone until the user signs in with Google, and everything keeps working
 * without a network or without Firebase at all.
 *
 * Signing in with Google is the only cloud entry point, so the first exchange and every later
 * push happen on their own. Guard rails live here rather than in buttons: a push is skipped
 * whenever the signed-in cloud account is not the account in use on this phone.
 */
object CloudSync {

    private const val TAG = "AthauraCloud"

    private val _state = MutableStateFlow(CloudState())
    val state: StateFlow<CloudState> = _state.asStateFlow()

    private val uploadMutex = Mutex()
    private var autoSyncJob: Job? = null

    /** Application context for the two timestamps the privacy card shows; set on startup. */
    private var appContext: Context? = null

    /** False when the build has no google-services.json, so the UI can stay out of the way. */
    fun isConfigured(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    /**
     * The last success and failure live on disk: without them every cold start claimed "nothing has
     * been copied yet", which is exactly the wrong thing to tell someone relying on a backup.
     */
    private suspend fun loadHistory() {
        val ctx = appContext ?: return
        val (lastSync, lastFailure) = Persistence.cloudTimestamps(ctx)
        _state.value = _state.value.copy(
            lastSyncMillis = lastSync,
            lastFailureMillis = lastFailure
        )
    }

    private suspend fun rememberTimestamps() {
        val ctx = appContext ?: return
        val state = _state.value
        Persistence.saveCloudTimestamps(ctx, state.lastSyncMillis, state.lastFailureMillis)
    }

    /** True while a Google account is carrying a copy of this phone's entries. */
    fun backupActive(): Boolean = _state.value.signedInEmail != null

    fun refreshSignedIn() {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        _state.value = _state.value.copy(signedInEmail = user?.email)
    }

    /**
     * Pushes changes on their own after the user logs something. Debounced, and skipped while
     * signed out, so saving a mood does not fire five uploads in a row.
     */
    @OptIn(FlowPreview::class)
    fun startAutoSync(context: Context, scope: CoroutineScope) {
        if (!isConfigured(context) || autoSyncJob != null) return
        appContext = context.applicationContext
        refreshSignedIn()
        autoSyncJob = scope.launch {
            loadHistory()
            combine(
                LocalTrackingStore.entries,
                LocalProfileStore.profile,
                EducationStore.bookmarks
            ) { logs, profile, bookmarks -> Triple(logs, profile, bookmarks) }
                .drop(1) // the first emission is just what hydration loaded
                .debounce(1_500)
                .collect {
                    // firstSyncAfterSignIn already pushed just now; a second identical write
                    // within a few seconds is pure waste.
                    val sinceLastSync = System.currentTimeMillis() - (_state.value.lastSyncMillis ?: 0L)
                    if (_state.value.signedInEmail != null && sinceLastSync > 3_000) {
                        upload(automatic = true)
                    }
                }
        }
    }

    /** Uploads this account's entries. Returns an error message, or null on success. */
    suspend fun upload(automatic: Boolean = false): String? = uploadMutex.withLock {
        val user = currentUser() ?: return "Sign in to the cloud first."
        if (!sameAccountAsPhone(user)) return null
        _state.value = _state.value.copy(busy = true, error = null)
        val result = runCatching {
            val db = FirebaseFirestore.getInstance()
            val root = db.collection("users").document(user.uid)
            val profile = LocalProfileStore.profile.value
            val logs = LocalTrackingStore.entries.value

            root.collection("profile").document("main").set(
                mapOf(
                    "displayName" to profile.displayName,
                    "cycleLength" to profile.cycleLength,
                    "periodDuration" to profile.periodDuration,
                    "lastPeriodStartEpochDay" to profile.lastPeriodStart?.toEpochDay(),
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()

            // One document per day: a single device sync cannot overwrite the whole history.
            logs.values.chunked(400).forEach { batch ->
                val write = db.batch()
                batch.forEach { entry ->
                    write.set(
                        root.collection("logs").document(entry.date.toString()),
                        mapOf(
                            "date" to entry.date.toEpochDay(),
                            "mood" to entry.mood,
                            "flow" to entry.menstrualFlow,
                            "pain" to entry.painIntensity,
                            "energy" to entry.energyLevel,
                            "symptoms" to entry.symptoms,
                            "notes" to entry.notes,
                            "updatedAt" to System.currentTimeMillis()
                        )
                    )
                }
                write.commit().await()
            }

            val bookmarks = EducationStore.bookmarks.value
            val bookmarkWrite = db.batch()
            bookmarks.forEach { id ->
                bookmarkWrite.set(
                    root.collection("bookmarks").document(id),
                    mapOf("savedAt" to System.currentTimeMillis())
                )
            }
            bookmarkWrite.commit().await()

            root.collection("meta").document("sync").set(
                mapOf(
                    "logCount" to logs.size,
                    "bookmarkCount" to bookmarks.size,
                    "at" to System.currentTimeMillis()
                )
            ).await()
        }
        return result.fold(
            onSuccess = {
                Log.i(TAG, "pushed ${LocalTrackingStore.entries.value.size} entries to the cloud")
                _state.value = _state.value.copy(
                    busy = false,
                    lastSyncMillis = System.currentTimeMillis(),
                    lastFailureMillis = null,
                    error = null
                )
                rememberTimestamps()
                null
            },
            onFailure = { error ->
                Log.e(TAG, "upload failed", error)
                val shown = friendly(error)
                _state.value = _state.value.copy(
                    busy = false,
                    lastFailureMillis = System.currentTimeMillis(),
                    error = shown
                )
                rememberTimestamps()
                if (automatic) null else shown
            }
        )
    }

    /**
     * Runs once, right after a Google sign-in on the Log in screen. Signing in with Google in this
     * app only has one purpose, the cloud copy, so the first exchange happens without extra taps:
     * an empty phone pulls the cloud down, anything else pushes up. Auto-sync stays on afterwards.
     */
    suspend fun firstSyncAfterSignIn(context: Context) {
        if (!isConfigured(context)) return
        appContext = context.applicationContext
        val user = currentUser() ?: return
        if (!sameAccountAsPhone(user)) return
        val localCount = LocalTrackingStore.entries.value.size
        val cloudHasLogs = runCatching {
            val meta = FirebaseFirestore.getInstance()
                .collection("users").document(user.uid)
                .collection("meta").document("sync")
                .get().await()
            meta.exists() && (meta.getLong("logCount") ?: 0L) > 0L
        }.getOrDefault(false)
        runCatching {
            if (localCount == 0 && cloudHasLogs) restore() else upload(automatic = true)
        }
    }

    /** Drops the cloud session. Called when the phone account is logged out. */
    fun signOut() {
        runCatching { FirebaseAuth.getInstance().signOut() }
        _state.value = CloudState()
    }

    /**
     * One cloud account can sit next to several phone profiles. Pushing the wrong profile into
     * someone's private space would mix two people's entries, so the cloud copy only ever travels
     * for the account that is open on this phone.
     */
    private fun sameAccountAsPhone(user: FirebaseUser): Boolean {
        val phoneEmail = com.athaura.app.data.auth.LocalAuthRepository.session.value?.email
        val cloudEmail = user.email
        val same = phoneEmail != null && cloudEmail != null && phoneEmail.equals(cloudEmail, true)
        if (!same) Log.i(TAG, "cloud copy paused: signed in as $cloudEmail, phone uses $phoneEmail")
        return same
    }

    /**
     * Pulls the cloud copy into this phone. Days present in the cloud win, days only on the phone
     * stay, so restoring on a second device never wipes entries made here.
     */
    suspend fun restore(): String? {
        val user = currentUser() ?: return "Sign in to the cloud first."
        if (!sameAccountAsPhone(user)) return null
        _state.value = _state.value.copy(busy = true, error = null)
        val result = runCatching {
            val db = FirebaseFirestore.getInstance()
            val root = db.collection("users").document(user.uid)

            val profile = root.collection("profile").document("main").get().await()
            if (profile.exists()) {
                (profile.getLong("cycleLength"))?.toInt()?.let(LocalProfileStore::setCycleLength)
                (profile.getLong("periodDuration"))?.toInt()?.let(LocalProfileStore::setPeriodDuration)
                profile.getLong("lastPeriodStartEpochDay")?.let { epoch ->
                    LocalProfileStore.setLastPeriodStart(LocalDate.ofEpochDay(epoch))
                }
                profile.getString("displayName")?.takeIf { it.isNotBlank() }
                    ?.let(LocalProfileStore::setDisplayName)
            }

            val remoteLogs = root.collection("logs").get().await().documents.mapNotNull { doc ->
                val epoch = doc.getLong("date") ?: return@mapNotNull null
                DailyTracking(
                    date = LocalDate.ofEpochDay(epoch),
                    mood = doc.getString("mood"),
                    symptoms = (doc.get("symptoms") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                    menstrualFlow = doc.getString("flow"),
                    painIntensity = doc.getLong("pain")?.toInt(),
                    energyLevel = doc.getLong("energy")?.toInt(),
                    notes = doc.getString("notes")
                )
            }

            val merged = LocalTrackingStore.entries.value.toMutableMap()
            remoteLogs.forEach { merged[it.date] = it }
            LocalTrackingStore.replaceAll(merged)

            val remoteBookmarks = root.collection("bookmarks").get().await().documents.map { it.id }
            EducationStore.replace((EducationStore.bookmarks.value + remoteBookmarks).toSet())
            remoteLogs.size
        }
        return result.fold(
            onSuccess = { restored ->
                Log.i(TAG, "pulled $restored entries from the cloud")
                _state.value = _state.value.copy(
                    busy = false,
                    lastSyncMillis = System.currentTimeMillis(),
                    lastFailureMillis = null,
                    error = null
                )
                rememberTimestamps()
                null
            },
            onFailure = { error ->
                Log.e(TAG, "restore failed", error)
                val shown = friendly(error)
                _state.value = _state.value.copy(
                    busy = false,
                    lastFailureMillis = System.currentTimeMillis(),
                    error = shown
                )
                _state.value.error
            }
        )
    }

    private fun currentUser(): FirebaseUser? =
        runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

    private fun friendly(error: Throwable): String {
        val message = error.message.orEmpty()
        return when {
            message.contains("password is invalid", true) ||
                message.contains("INVALID_LOGIN_CREDENTIALS", true) -> "Email or password is incorrect."
            message.contains("network", true) -> "No connection. Your entries are still on this phone."
            message.contains("email address is already in use", true) ->
                "That email already has a cloud account. Sign in instead."
            message.contains("badly formatted", true) -> "That email does not look right."
            message.contains("least 6 characters", true) -> "Use at least 6 characters."
            message.contains("CONFIGURATION_NOT_FOUND", true) ||
                message.contains("OPERATION_NOT_ALLOWED", true) ->
                "Cloud sign-in is not switched on for this project yet."
            message.contains("API key not valid", true) ||
                message.contains("API_KEY_INVALID", true) -> "This build's Firebase key is not accepted."
            else -> "Cloud request failed: ${message.take(120)}"
        }
    }
}
