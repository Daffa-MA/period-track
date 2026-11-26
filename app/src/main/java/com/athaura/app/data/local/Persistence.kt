package com.athaura.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.athaura.app.data.education.EducationStore
import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.ui.theme.ThemeController
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

val Context.athauraDataStore: DataStore<Preferences> by preferencesDataStore(name = "athaura")

/**
 * On-disk home for the two things the app must not lose: who the user is (cycle baseline)
 * and what they logged. Everything else is derived from these.
 */
object Persistence {

    /**
     * Everything the user logs belongs to one account, not to the phone. Keys are suffixed
     * with the account email so a second person signing up on the same device starts empty
     * instead of reading someone else's health data.
     */
    /** Read outside this class (cloud sync keeps its switch next to the other device prefs). */

    private object Keys {
        val darkTheme = booleanPreferencesKey("dark_theme")
        /** Device-level: either this phone pushes changes automatically or it does not. */
        val cloudAutoSync = booleanPreferencesKey("cloud_auto_sync")
        /** Kept device-wide only for migration; the real flag is per account. */
        val legacyOnboardingSkipped = booleanPreferencesKey("onboarding_skipped")
        fun onboardingSkipped(email: String) = booleanPreferencesKey("onboarding_skipped:$email")

        // Legacy, device-wide keys from before accounts existed. Read once, then migrated.
        val legacyName = stringPreferencesKey("profile_name")
        val legacyCycleLength = intPreferencesKey("cycle_length")
        val legacyPeriodDuration = intPreferencesKey("period_duration")
        val legacyLastPeriod = longPreferencesKey("last_period_start_epoch_day")
        val legacyLogs = stringPreferencesKey("daily_logs_json")

        fun name(email: String) = stringPreferencesKey("profile_name:$email")
        fun cycleLength(email: String) = intPreferencesKey("cycle_length:$email")
        fun periodDuration(email: String) = intPreferencesKey("period_duration:$email")
        fun lastPeriod(email: String) = longPreferencesKey("last_period_start_epoch_day:$email")
        fun logs(email: String) = stringPreferencesKey("daily_logs_json:$email")
        fun bookmarks(email: String) = stringPreferencesKey("article_bookmarks:$email")
    }

    /** Email whose data is currently in memory; null while signed out. */
    private val activeAccount = MutableStateFlow<String?>(null)

    /**
     * Loads the signed-in account into memory. Called once before the first frame and again
     * on every login/registration. A null email clears memory instead of showing stale data.
     */
    suspend fun hydrate(context: Context, email: String?) {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return
        prefs[Keys.darkTheme]?.let(ThemeController::setDark)

        if (email == null) {
            activeAccount.value = null
            clearInMemory()
            return
        }

        migrateLegacyKeys(context, prefs, email)

        val scoped = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: prefs
        // Onboarding is per account: a new account still needs its own setup step. The old
        // device-wide flag is honoured once for the account that is signing in now.
        val skipped = scoped[Keys.onboardingSkipped(email)]
            ?: scoped[Keys.legacyOnboardingSkipped]
            ?: false
        if (scoped[Keys.onboardingSkipped(email)] == null && skipped) {
            runCatching { context.athauraDataStore.edit { it[Keys.onboardingSkipped(email)] = true } }
        }
        OnboardingState.restore(skipped)
        LocalProfileStore.replace(
            CycleProfile(
                displayName = PrefCrypto.decrypt(scoped[Keys.name(email)]) ?: "Guest",
                cycleLength = scoped[Keys.cycleLength(email)] ?: 28,
                periodDuration = scoped[Keys.periodDuration(email)] ?: 5,
                lastPeriodStart = scoped[Keys.lastPeriod(email)]?.let { epoch ->
                    runCatching { LocalDate.ofEpochDay(epoch) }.getOrNull()
                }
            )
        )
        LocalTrackingStore.replaceAll(decodeLogs(PrefCrypto.decrypt(scoped[Keys.logs(email)])))
        EducationStore.replace(decodeBookmarks(PrefCrypto.decrypt(scoped[Keys.bookmarks(email)])))
        activeAccount.value = email
    }

    fun clearInMemory() {
        LocalProfileStore.replace(CycleProfile())
        LocalTrackingStore.replaceAll(emptyMap())
        EducationStore.clear()
    }

    /**
     * Sign-out. The account must be detached *before* memory is cleared, otherwise the
     * debounced autosave still has an owner and writes the empty profile over real data
     * (this is how the user's name turned into "Guest").
     */
    fun detach() {
        activeAccount.value = null
        clearInMemory()
    }

    /** Deletes the stored profile and logs of one account (used by "delete account, and logs"). */
    suspend fun purgeAccount(context: Context, email: String) {
        runCatching {
            context.athauraDataStore.edit { prefs ->
                prefs.remove(Keys.name(email))
                prefs.remove(Keys.cycleLength(email))
                prefs.remove(Keys.periodDuration(email))
                prefs.remove(Keys.lastPeriod(email))
                prefs.remove(Keys.logs(email))
                prefs.remove(Keys.bookmarks(email))
                prefs.remove(Keys.onboardingSkipped(email))
            }
        }
        if (activeAccount.value == email) {
            activeAccount.value = null
            clearInMemory()
        }
    }

    /**
     * Upgrades a pre-account install: the device-wide keys were, by definition, that single
     * user's data, so they move to the first account that signs in.
     */
    private suspend fun migrateLegacyKeys(context: Context, prefs: Preferences, email: String) {
        val hasLegacy = prefs[Keys.legacyName] != null || prefs[Keys.legacyLogs] != null
        val alreadyScoped = prefs[Keys.name(email)] != null || prefs[Keys.logs(email)] != null
        if (!hasLegacy || alreadyScoped) return

        runCatching {
            context.athauraDataStore.edit { store ->
                store[Keys.legacyName]?.let { store[Keys.name(email)] = it }
                store[Keys.legacyCycleLength]?.let { store[Keys.cycleLength(email)] = it }
                store[Keys.legacyPeriodDuration]?.let { store[Keys.periodDuration(email)] = it }
                store[Keys.legacyLastPeriod]?.let { store[Keys.lastPeriod(email)] = it }
                store[Keys.legacyLogs]?.let { store[Keys.logs(email)] = it }
                store.remove(Keys.legacyName)
                store.remove(Keys.legacyCycleLength)
                store.remove(Keys.legacyPeriodDuration)
                store.remove(Keys.legacyLastPeriod)
                store.remove(Keys.legacyLogs)
            }
        }
    }

    /** Writes back whenever the profile or the logs change, coalescing bursts. */
    @OptIn(FlowPreview::class)
    fun startAutoSave(context: Context, scope: CoroutineScope) {
        scope.launch {
            combine(
                LocalProfileStore.profile,
                LocalTrackingStore.entries,
                activeAccount
            ) { profile, entries, email -> Triple(profile, entries, email) }
                .debounce(250)
                .collect { (profile, entries, email) ->
                    if (email == null) return@collect // signed out: nothing to own this data
                    runCatching {
                        context.athauraDataStore.edit { prefs ->
                            prefs[Keys.name(email)] = PrefCrypto.encrypt(profile.displayName)
                            prefs[Keys.cycleLength(email)] = profile.cycleLength
                            prefs[Keys.periodDuration(email)] = profile.periodDuration
                            profile.lastPeriodStart?.let { prefs[Keys.lastPeriod(email)] = it.toEpochDay() }
                                ?: prefs.remove(Keys.lastPeriod(email))
                            prefs[Keys.logs(email)] = PrefCrypto.encrypt(encodeLogs(entries))
                        }
                    }
                }
        }
        scope.launch {
            EducationStore.bookmarks.collect { ids ->
                val email = activeAccount.value ?: return@collect
                runCatching {
                    context.athauraDataStore.edit { prefs ->
                        if (ids.isEmpty()) prefs.remove(Keys.bookmarks(email))
                        else prefs[Keys.bookmarks(email)] = PrefCrypto.encrypt(ids.joinToString(","))
                    }
                }
            }
        }
        scope.launch {
            OnboardingState.skipped.collect { skipped ->
                val owner = activeAccount.value ?: return@collect
                runCatching {
                    context.athauraDataStore.edit { prefs ->
                        prefs[Keys.onboardingSkipped(owner)] = skipped
                    }
                }
            }
        }
        scope.launch {
            // Theme is tiny and changes rarely; save it on its own.
            ThemeController.changes.collect { dark ->
                runCatching {
                    context.athauraDataStore.edit { prefs ->
                        if (dark == null) prefs.remove(Keys.darkTheme) else prefs[Keys.darkTheme] = dark
                    }
                }
            }
        }
    }

    internal fun encodeLogs(entries: Map<LocalDate, DailyTracking>): String {
        val array = JSONArray()
        entries.values.sortedBy { it.date }.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("date", entry.date.toEpochDay())
                    put("mood", entry.mood ?: JSONObject.NULL)
                    put("flow", entry.menstrualFlow ?: JSONObject.NULL)
                    put("pain", entry.painIntensity ?: JSONObject.NULL)
                    put("energy", entry.energyLevel ?: JSONObject.NULL)
                    put("notes", entry.notes ?: JSONObject.NULL)
                    put("symptoms", JSONArray(entry.symptoms))
                }
            )
        }
        return array.toString()
    }

    internal fun decodeLogs(raw: String?): Map<LocalDate, DailyTracking> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<LocalDate, DailyTracking>()
        runCatching {
            val array = JSONArray(raw)
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val date = LocalDate.ofEpochDay(item.optLong("date"))
                val symptoms = item.optJSONArray("symptoms")?.let { list ->
                    (0 until list.length()).mapNotNull { list.optString(it).takeIf(String::isNotBlank) }
                }.orEmpty()
                result[date] = DailyTracking(
                    date = date,
                    mood = item.optStringOrNull("mood"),
                    symptoms = symptoms,
                    menstrualFlow = item.optStringOrNull("flow"),
                    painIntensity = if (item.isNull("pain")) null else item.optInt("pain"),
                    energyLevel = if (item.isNull("energy")) null else item.optInt("energy"),
                    notes = item.optStringOrNull("notes")
                )
            }
        }
        return result
    }

    private fun decodeBookmarks(raw: String?): Set<String> =
        raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
