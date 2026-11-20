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
import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.ui.theme.ThemeController
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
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

    private object Keys {
        val name = stringPreferencesKey("profile_name")
        val cycleLength = intPreferencesKey("cycle_length")
        val periodDuration = intPreferencesKey("period_duration")
        val lastPeriod = longPreferencesKey("last_period_start_epoch_day")
        val logs = stringPreferencesKey("daily_logs_json")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val onboardingSkipped = booleanPreferencesKey("onboarding_skipped")
    }

    /** Called once before the first frame; a small preferences read, not a database migration. */
    suspend fun hydrate(context: Context) {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return

        LocalProfileStore.replace(
            CycleProfile(
                displayName = prefs[Keys.name] ?: "Guest",
                cycleLength = prefs[Keys.cycleLength] ?: 28,
                periodDuration = prefs[Keys.periodDuration] ?: 5,
                lastPeriodStart = prefs[Keys.lastPeriod]?.let { epoch ->
                    runCatching { LocalDate.ofEpochDay(epoch) }.getOrNull()
                }
            )
        )
        LocalTrackingStore.replaceAll(decodeLogs(prefs[Keys.logs]))
        prefs[Keys.darkTheme]?.let(ThemeController::setDark)
        OnboardingState.restore(prefs[Keys.onboardingSkipped] ?: false)
    }

    /** Writes back whenever the profile or the logs change, coalescing bursts. */
    @OptIn(FlowPreview::class)
    fun startAutoSave(context: Context, scope: CoroutineScope) {
        scope.launch {
            combine(LocalProfileStore.profile, LocalTrackingStore.entries) { profile, entries ->
                profile to entries
            }
                .debounce(250)
                .collect { (profile, entries) ->
                    runCatching {
                        context.athauraDataStore.edit { prefs ->
                            prefs[Keys.name] = profile.displayName
                            prefs[Keys.cycleLength] = profile.cycleLength
                            prefs[Keys.periodDuration] = profile.periodDuration
                            profile.lastPeriodStart?.let { prefs[Keys.lastPeriod] = it.toEpochDay() }
                                ?: prefs.remove(Keys.lastPeriod)
                            prefs[Keys.logs] = encodeLogs(entries)
                        }
                    }
                }
        }
        scope.launch {
            OnboardingState.skipped.collect { skipped ->
                runCatching {
                    context.athauraDataStore.edit { prefs -> prefs[Keys.onboardingSkipped] = skipped }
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

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
