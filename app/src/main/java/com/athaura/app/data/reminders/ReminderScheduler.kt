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

/** Read by MainActivity to land on the Log screen when a reminder is tapped. */
const val EXTRA_OPEN_LOG = "com.athaura.app.extra.OPEN_LOG"
internal const val DAILY_WORK = "athaura_daily_log_reminder"
internal const val PERIOD_WORK = "athaura_period_reminder"

/**
 * Scheduling entry point. Every call is idempotent: enabling, disabling and changing the time
 * all end in the same state, so a missed call cannot leave duplicate work behind.
 */
object ReminderScheduler {

    fun apply(
        context: Context,
        settings: ReminderSettings,
        // A seam for tests: the permission itself cannot be revoked inside a running process
        // without the system killing it, but this branch still needs coverage.
        permissionsOk: Boolean = canNotify(context)
    ) {
        val manager = WorkManager.getInstance(context.applicationContext)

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
/** Which reminder to sample: the daily nudge, or the one before the predicted period. */
enum class TestNotificationKind { DailyLog, Period }

internal fun sendTestNotification(
    context: Context,
    discreet: Boolean,
    kind: TestNotificationKind = TestNotificationKind.DailyLog
) {
    // The sample is the real copy, so "preview" shows what the real reminder will say.
    val profile = com.athaura.app.data.local.LocalProfileStore.profile.value
    val copy = when (kind) {
        TestNotificationKind.DailyLog -> ReminderCopy.dailyLog(
            state = com.athaura.app.domain.usecase.CycleStateCalculator.calculate(
                com.athaura.app.data.local.CycleDataProvider.get()
            ),
            discreet = discreet
        )
        TestNotificationKind.Period -> ReminderCopy.periodReminder(
            // Preview the notice as it will actually arrive: on the heads-up day, which is
            // "daysBefore" ahead — not the real distance, which the reminder never says.
            daysBefore = ReminderStore.settings.value.periodDaysBefore,
            cycleLength = profile.cycleLength,
            discreet = discreet
        )
    }
    ReminderNotifications.show(context, id = 1003, title = copy.title, body = copy.body)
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
            // A reminder exists to get today logged, so it opens the Log screen, not the home tab.
            putExtra(EXTRA_OPEN_LOG, true)
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel(context))
            // Filled silhouette: the outline droplet vanishes once Android masks the alpha channel.
            .setSmallIcon(R.drawable.ic_notification_droplet)
            .setColor(0xFF9A3D54.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        // Guarded by the canNotify check at the top of this function; lint cannot follow the
        // early return, so the call is annotated rather than double-checked.
        @android.annotation.SuppressLint("MissingPermission")
        fun post() = NotificationManagerCompat.from(context).notify(id, notification)
        runCatching { post() }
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

        Persistence.hydrateActiveAccount(context)
        val copy = ReminderCopy.dailyLog(
            state = com.athaura.app.domain.usecase.CycleStateCalculator.calculate(
                com.athaura.app.data.local.CycleDataProvider.get()
            ),
            discreet = settings.discreet
        )
        ReminderNotifications.show(context, id = 1001, title = copy.title, body = copy.body)
        return Result.success()
    }

    private suspend fun loggedToday(context: Context): Boolean =
        Persistence.hasEntryOn(
            context = context,
            email = com.athaura.app.data.auth.LocalAuthRepository.session.value?.email,
            date = LocalDate.now()
        )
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

        // A worker can be the first thing to run after a reboot, so load the profile itself.
        Persistence.hydrateActiveAccount(context)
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
        if (ReminderPrefs.periodSentFor(context) == predicted.toString()) {
            return Result.success()
        }

        // On the predicted day itself the heads-up has already passed, so say "today" instead.
        val daysAhead = java.time.temporal.ChronoUnit.DAYS.between(today, predicted).toInt()
        val copy = ReminderCopy.periodReminder(
            daysBefore = daysAhead.coerceAtLeast(0),
            cycleLength = baseline.cycleLength,
            discreet = settings.discreet
        )
        ReminderNotifications.show(context, id = 1002, title = copy.title, body = copy.body)
        ReminderPrefs.markPeriodSent(context, predicted.toString())
        return Result.success()
    }
}
