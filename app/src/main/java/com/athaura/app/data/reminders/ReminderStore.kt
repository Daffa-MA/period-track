package com.athaura.app.data.reminders

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.athaura.app.data.local.athauraDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Reminder preferences. Device-level on purpose: notifications belong to this phone, not to
 * one account, and they are cancelled when the account sign-in changes.
 */
data class ReminderSettings(
    val dailyLogEnabled: Boolean = false,
    val dailyHour: Int = 20,
    val dailyMinute: Int = 0,
    val periodEnabled: Boolean = false,
    val periodDaysBefore: Int = 2,
    /** Keeps the notification text free of anything cycle-specific. */
    val discreet: Boolean = true
)

object ReminderStore {
    private val _settings = MutableStateFlow(ReminderSettings())
    val settings: StateFlow<ReminderSettings> = _settings.asStateFlow()

    fun replace(settings: ReminderSettings) {
        _settings.value = settings
    }

    fun setDailyLogEnabled(enabled: Boolean) = _settings.update { it.copy(dailyLogEnabled = enabled) }
    fun setDailyTime(hour: Int, minute: Int) =
        _settings.update { it.copy(dailyHour = hour, dailyMinute = minute) }
    fun setPeriodEnabled(enabled: Boolean) = _settings.update { it.copy(periodEnabled = enabled) }
    fun setPeriodDaysBefore(days: Int) =
        _settings.update { it.copy(periodDaysBefore = days.coerceIn(1, 7)) }
    fun setDiscreet(discreet: Boolean) = _settings.update { it.copy(discreet = discreet) }
}

/** Persistence for [ReminderSettings]; kept out of the per-account profile keys. */
object ReminderPrefs {
    private object Keys {
        val dailyEnabled = booleanPreferencesKey("reminder_daily_enabled")
        val dailyHour = intPreferencesKey("reminder_daily_hour")
        val dailyMinute = intPreferencesKey("reminder_daily_minute")
        val periodEnabled = booleanPreferencesKey("reminder_period_enabled")
        val periodDaysBefore = intPreferencesKey("reminder_period_days_before")
        val discreet = booleanPreferencesKey("reminder_discreet")
    }

    suspend fun load(context: Context) {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return
        ReminderStore.replace(
            ReminderSettings(
                dailyLogEnabled = prefs[Keys.dailyEnabled] ?: false,
                dailyHour = prefs[Keys.dailyHour] ?: 20,
                dailyMinute = prefs[Keys.dailyMinute] ?: 0,
                periodEnabled = prefs[Keys.periodEnabled] ?: false,
                periodDaysBefore = prefs[Keys.periodDaysBefore] ?: 2,
                discreet = prefs[Keys.discreet] ?: true
            )
        )
    }

    suspend fun save(context: Context, settings: ReminderSettings) {
        runCatching {
            context.athauraDataStore.edit { prefs ->
                prefs[Keys.dailyEnabled] = settings.dailyLogEnabled
                prefs[Keys.dailyHour] = settings.dailyHour
                prefs[Keys.dailyMinute] = settings.dailyMinute
                prefs[Keys.periodEnabled] = settings.periodEnabled
                prefs[Keys.periodDaysBefore] = settings.periodDaysBefore
                prefs[Keys.discreet] = settings.discreet
            }
        }
    }
}

/** Pure date maths, so the scheduling rules can be unit tested without Android. */
object ReminderSchedule {

    /** Delay until the next occurrence of [hour]:[minute], never negative or zero. */
    fun delayUntilNext(
        now: LocalDateTime,
        hour: Int,
        minute: Int
    ): Long {
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute))
        if (!target.isAfter(now)) target = target.plusDays(1)
        return java.time.Duration.between(now, target).toMillis().coerceAtLeast(60_000L)
    }

    /** The daily nudge only makes sense when the reminder is on and today is still empty. */
    fun shouldRemindDaily(enabled: Boolean, loggedToday: Boolean): Boolean = enabled && !loggedToday

    /**
     * True while today is inside the reminder window that opens [daysBefore] days before the
     * predicted period. The window stays open until the predicted day, so a reminder missed
     * because the phone was off still arrives later instead of being dropped for that cycle.
     */
    fun shouldNotifyPeriod(today: LocalDate, predicted: LocalDate, daysBefore: Int): Boolean {
        val openFrom = predicted.minusDays(daysBefore.toLong())
        return !today.isBefore(openFrom) && today.isBefore(predicted)
    }

    /** The date of the next predicted period, or null when nothing is predicted. */
    fun periodReminderDate(
        lastPeriodStart: LocalDate?,
        cycleLength: Int,
        daysBefore: Int,
        today: LocalDate
    ): LocalDate? {
        if (lastPeriodStart == null) return null
        val nextPeriod = lastPeriodStart.plusDays(cycleLength.toLong())
        // Keep stepping forward if several cycles were missed, but never guess beyond a year.
        var predicted = nextPeriod
        var guard = 0
        while (!predicted.isAfter(today.plusDays(daysBefore.toLong() - 1)) && guard < 13) {
            predicted = predicted.plusDays(cycleLength.toLong())
            guard++
        }
        return predicted
    }
}
