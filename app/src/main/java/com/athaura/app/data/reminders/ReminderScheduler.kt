package com.athaura.app.data.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.athaura.app.MainActivity
import com.athaura.app.R
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.Persistence
import com.athaura.app.data.local.athauraDataStore
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

private const val CHANNEL_ID = "athaura_reminders"
private const val DAILY_WORK = "athaura_daily_log_reminder"
private const val PERIOD_WORK = "athaura_period_reminder"

/**
 * Scheduling entry point. Every call is idempotent: enabling, disabling and changing the time
 * all end in the same state, so a missed call cannot leave duplicate work behind.
 */
object ReminderScheduler {

    fun apply(context: Context, settings: ReminderSettings) {
        val manager = WorkManager.getInstance(context.applicationContext)
        val permissionsOk = canNotify(context)

        if (!settings.dailyLogEnabled || !permissionsOk) {
            manager.cancelUniqueWork(DAILY_WORK)
        } else {
            val delay = ReminderSchedule.delayUntilNext(
                LocalDateTime.now(),
                settings.dailyHour,
                settings.dailyMinute
            )
            manager.enqueueUniquePeriodicWork(
                DAILY_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<DailyLogReminderWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .build()
            )
        }

        if (!settings.periodEnabled || !permissionsOk) {
            manager.cancelUniqueWork(PERIOD_WORK)
        } else {
            val delay = ReminderSchedule.delayUntilNext(LocalDateTime.now(), 9, 0)
            manager.enqueueUniquePeriodicWork(
                PERIOD_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<PeriodReminderWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .build()
            )
        }
    }

    fun cancelAll(context: Context) {
        val manager = WorkManager.getInstance(context.applicationContext)
        manager.cancelUniqueWork(DAILY_WORK)
        manager.cancelUniqueWork(PERIOD_WORK)
    }

    fun canNotify(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
}

/** Sends one sample notification so the user can confirm the channel and permission work. */
internal fun sendTestNotification(context: Context, discreet: Boolean) {
    if (discreet) {
        ReminderNotifications.show(
            context,
            id = 1003,
            title = "Athaura",
            body = "A reminder is waiting for you."
        )
    } else {
        ReminderNotifications.show(
            context,
            id = 1003,
            title = "This is how reminders look",
            body = "You can turn them off again at any time in Settings."
        )
    }
}

internal object ReminderNotifications {
    fun channel(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val existing = manager?.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily log nudges and period reminders you turned on yourself."
                }
                manager?.createNotificationChannel(channel)
            }
        }
        return CHANNEL_ID
    }

    fun show(context: Context, id: Int, title: String, body: String) {
        if (!ReminderScheduler.canNotify(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel(context))
            .setSmallIcon(R.drawable.ic_droplet)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}

/** Fires once a day at the user's chosen time, and stays quiet if the day is already logged. */
class DailyLogReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        ReminderPrefs.load(context)
        val settings = ReminderStore.settings.value
        if (!ReminderSchedule.shouldRemindDaily(settings.dailyLogEnabled, loggedToday(context))) {
            return Result.success()
        }

        if (settings.discreet) {
            ReminderNotifications.show(
                context,
                id = 1001,
                title = "Athaura",
                body = "A reminder is waiting for you."
            )
        } else {
            ReminderNotifications.show(
                context,
                id = 1001,
                title = "How are you feeling today?",
                body = "Logging takes a few seconds and keeps your pattern accurate."
            )
        }
        return Result.success()
    }

    private suspend fun loggedToday(context: Context): Boolean {
        val prefs = runCatching { context.athauraDataStore.data.first() }.getOrNull() ?: return false
        val email = prefs[androidx.datastore.preferences.core.stringPreferencesKey("account_email")]
        val logs = if (email != null) {
            prefs[androidx.datastore.preferences.core.stringPreferencesKey("daily_logs_json:$email")]
        } else {
            null
        }
        return Persistence.decodeLogs(logs).containsKey(LocalDate.now())
    }
}

/** Fires on the day that is [ReminderSettings.periodDaysBefore] days before the estimate. */
class PeriodReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        ReminderPrefs.load(context)
        val settings = ReminderStore.settings.value
        if (!settings.periodEnabled) return Result.success()

        val baseline = LocalProfileStore.profile.value
        val today = LocalDate.now()
        val predicted = ReminderSchedule.periodReminderDate(
            lastPeriodStart = baseline.lastPeriodStart,
            cycleLength = baseline.cycleLength,
            daysBefore = settings.periodDaysBefore,
            today = today
        ) ?: return Result.success()

        if (!ReminderSchedule.shouldNotifyPeriod(today, predicted, settings.periodDaysBefore)) {
            return Result.success()
        }

        if (settings.discreet) {
            ReminderNotifications.show(
                context,
                id = 1002,
                title = "Athaura",
                body = "A reminder is waiting for you."
            )
        } else {
            val days = settings.periodDaysBefore
            ReminderNotifications.show(
                context,
                id = 1002,
                title = "Your period is expected in $days ${if (days == 1) "day" else "days"}",
                body = "This is an estimate from your own cycle length, not a certainty."
            )
        }
        return Result.success()
    }
}
