package com.athaura.app.data.plus

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.athaura.app.data.local.athauraDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

enum class PlusPlan { None, Monthly, Yearly }

data class PlusState(
    val active: Boolean = false,
    val plan: PlusPlan = PlusPlan.None,
    val verifiedAtMillis: Long? = null
) {
    /**
     * Play is the source of truth, but the app must still open offline. Two weeks of grace keeps a
     * paying user working on a plane, while stoping an expired subscription from lingering forever.
     */
    fun isValid(nowMillis: Long, graceDays: Long = GRACE_DAYS): Boolean {
        if (!active) return false
        val verified = verifiedAtMillis ?: return false
        return nowMillis - verified <= graceDays * 24 * 60 * 60 * 1000
    }

    companion object {
        const val GRACE_DAYS = 14L
    }
}

/**
 * Who has Plus.
 *
 * Phase 1 has no backend, so the entitlement follows the device's Play account rather than the local
 * app account — a documented consequence, not an oversight (see docs/PLUS_PLAN.md §3).
 */
object PlusEntitlement {

    private val _state = MutableStateFlow(PlusState())
    val state: StateFlow<PlusState> = _state.asStateFlow()

    private object Keys {
        val active = booleanPreferencesKey("plus_active")
        val plan = stringPreferencesKey("plus_plan")
        val verifiedAt = longPreferencesKey("plus_verified_at")
    }

    suspend fun load(context: Context) {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return
        _state.value = PlusState(
            active = prefs[Keys.active] ?: false,
            plan = when (prefs[Keys.plan]) {
                PlusPlan.Monthly.name -> PlusPlan.Monthly
                PlusPlan.Yearly.name -> PlusPlan.Yearly
                else -> PlusPlan.None
            },
            verifiedAtMillis = prefs[Keys.verifiedAt]
        )
    }

    suspend fun save(context: Context, state: PlusState) {
        _state.value = state
        runCatching {
            context.athauraDataStore.edit { prefs ->
                prefs[Keys.active] = state.active
                prefs[Keys.plan] = state.plan.name
                state.verifiedAtMillis?.let { prefs[Keys.verifiedAt] = it }
                    ?: prefs.remove(Keys.verifiedAt)
            }
        }
    }

    /** True when Plus is unlocked right now, grace included. */
    fun isPlus(nowMillis: Long = System.currentTimeMillis()): Boolean =
        _state.value.isValid(nowMillis)

    fun current(): PlusState = _state.value
}
