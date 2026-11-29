package com.athaura.app

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.athaura.app.data.reminders.DAILY_WORK
import com.athaura.app.data.reminders.PERIOD_WORK
import com.athaura.app.data.reminders.ReminderScheduler
import com.athaura.app.data.reminders.ReminderSettings
import com.athaura.app.data.reminders.ReminderStore
import com.athaura.app.data.reminders.TestNotificationKind
import com.athaura.app.data.reminders.sendTestNotification
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Reminders are the only part of the app that reaches the user when it is closed, so a regression
 * here is silent: nothing appears, and no screen shows an error. These tests check the two halves
 * that can break independently — the work actually being scheduled, and the notification actually
 * being posted with the right copy.
 */
@RunWith(AndroidJUnit4::class)
class ReminderSchedulingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    private val settings = ReminderSettings(
        dailyLogEnabled = false,
        dailyHour = 20,
        dailyMinute = 0,
        periodEnabled = true,
        periodDaysBefore = 2,
        discreet = false
    )

    @Before
    fun setUp() {
        grantNotificationPermission(true)
        // pm grant returns before the app process sees the new permission, so wait for it here
        // rather than letting the first test in the class fail on a timing race.
        awaitPermission()
        manager.cancelAll()
        ReminderScheduler.cancelAll(context)
    }

    @After
    fun tearDown() {
        ReminderScheduler.cancelAll(context)
        manager.cancelAll()
        grantNotificationPermission(true)
    }

    @Test
    fun enablingThePeriodReminderSchedulesExactlyOnePeriodicJob() {
        ReminderScheduler.apply(context, settings, permissionsOk = true)

        val work = workStates(PERIOD_WORK)
        assertEquals("a duplicate job would fire the reminder twice", 1, work.size)
        assertEquals(WorkInfo.State.ENQUEUED, work.single())
    }

    @Test
    fun applyingTheSameSettingsTwiceDoesNotDuplicateTheJob() {
        ReminderScheduler.apply(context, settings, permissionsOk = true)
        ReminderScheduler.apply(context, settings, permissionsOk = true)

        assertEquals(1, workStates(PERIOD_WORK).size)
        assertEquals(1, countRunning(PERIOD_WORK))
    }

    @Test
    fun turningTheReminderOffCancelsTheJob() {
        ReminderScheduler.apply(context, settings, permissionsOk = true)
        ReminderScheduler.apply(context, settings.copy(periodEnabled = false), permissionsOk = true)

        assertTrue(
            "cancelled work must not stay enqueued: ${workStates(PERIOD_WORK)}",
            workStates(PERIOD_WORK).none { it == WorkInfo.State.ENQUEUED }
        )
    }

    @Test
    fun withoutNotificationPermissionNothingIsScheduled() {
        ReminderScheduler.apply(context, settings.copy(dailyLogEnabled = true), permissionsOk = false)

        // Scheduling work the user can never see only wastes battery.
        assertTrue(workStates(PERIOD_WORK).none { it == WorkInfo.State.ENQUEUED })
        assertTrue(workStates(DAILY_WORK).none { it == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun thePeriodPreviewPostsTheHeadsUpCopy() {
        ReminderScheduler.apply(context, settings, permissionsOk = true)
        ReminderStore.setPeriodDaysBefore(2)

        sendTestNotification(context, discreet = false, kind = TestNotificationKind.Period)

        val posted = postedCopy(1003)
        assertNotNull("the preview posted no notification at all", posted)
        assertEquals("Period expected in 2 days", posted!!.first)
        assertTrue(posted.second.contains("28-day cycle"))
    }

    @Test
    fun theDailyPreviewNamesTheCurrentPhase() {
        TestSeed.wipe()
        TestSeed.createAccount(
            name = "Reminder Test",
            email = "reminder.test@example.com",
            password = "athaura2026",
            onboardingDone = true
        )
        TestSeed.login("reminder.test@example.com", "athaura2026")
        TestSeed.setBaseline("reminder.test@example.com", daysAgo = 9)

        sendTestNotification(context, discreet = false, kind = TestNotificationKind.DailyLog)

        val posted = postedCopy(1003)
        assertNotNull(posted)
        // Day 10 of a 28-day cycle is the follicular phase: cycle-aware copy, not a generic nudge.
        assertEquals("Day 10 · follicular phase", posted!!.first)
    }

    @Test
    fun theDiscreetPreviewNeverMentionsTheCycle() {
        sendTestNotification(context, discreet = true, kind = TestNotificationKind.DailyLog)

        val posted = postedCopy(1003)
        assertNotNull(posted)
        assertEquals("Athaura", posted!!.first)
        listOf("period", "cycle", "luteal", "follicular", "ovulation", "day ")
            .forEach { word ->
                assertTrue(
                    "discreet notification leaked \"$word\": ${posted.second}",
                    !posted.second.contains(word, ignoreCase = true)
                )
            }
    }

    private fun workStates(name: String): List<WorkInfo.State> =
        WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(name)
            .get(10, TimeUnit.SECONDS)
            .map { it.state }

    /** Enqueued or currently running work: what "the job exists" means to a user. */
    private fun countRunning(name: String): Int =
        WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(name)
            .get(10, TimeUnit.SECONDS)
            .count { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING }

    /** Polls, because posting a notification crosses into the system service. */
    private fun postedCopy(id: Int, timeoutMs: Long = 3_000): Pair<String, String>? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val posted = manager.activeNotifications.firstOrNull { it.id == id }
            if (posted != null) {
                val title = posted.notification.extras.getCharSequence("android.title")?.toString() ?: ""
                val body = posted.notification.extras.getCharSequence("android.text")?.toString() ?: ""
                return title to body
            }
            Thread.sleep(50)
        }
        return null
    }

    private fun awaitPermission(timeoutMs: Long = 4_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline && !ReminderScheduler.canNotify(context)) {
            Thread.sleep(100)
        }
        assertTrue("POST_NOTIFICATIONS never took effect in this process", ReminderScheduler.canNotify(context))
    }

    private fun grantNotificationPermission(granted: Boolean) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val isGranted = ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
        if (isGranted == granted) return
        // Revoking this permission at runtime makes the system kill the app, so a test may only
        // ever grant it; the denied branches go through the permissionsOk seam instead.
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("pm grant ${context.packageName} $permission")
            .close()
    }
}
