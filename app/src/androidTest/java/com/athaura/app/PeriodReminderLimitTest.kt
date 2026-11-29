package com.athaura.app

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.athaura.app.data.reminders.PeriodReminderWorker
import com.athaura.app.data.reminders.ReminderPrefs
import com.athaura.app.data.reminders.ReminderScheduler
import com.athaura.app.data.reminders.ReminderSettings
import com.athaura.app.data.reminders.ReminderStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the real [PeriodReminderWorker] instead of trusting the date rule alone.
 *
 * The limit is the whole point of the reminder rework: heads-up on day H-N, again on the predicted
 * day, and silence in between. A unit test can pass while the worker ignores it, so these tests
 * assert what actually lands in the notification shade.
 */
@RunWith(AndroidJUnit4::class)
class PeriodReminderLimitTest {

    private val email = "limit.test@example.com"
    private val cycleLength = 28
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        grantNotificationPermission()
        manager.cancelAll()
        TestSeed.wipe()
        TestSeed.createAccount(name = "Limit Test", email = email, password = "athaura2026")
        TestSeed.login(email, "athaura2026")
        val settings = ReminderSettings(
            dailyLogEnabled = false,
            dailyHour = 20,
            dailyMinute = 0,
            periodEnabled = true,
            periodDaysBefore = 2,
            discreet = false
        )
        // The worker reloads settings from DataStore on every run, so memory alone would be ignored
        // and it would exit early thinking the reminder is off.
        runBlocking { ReminderPrefs.save(context, settings) }
        ReminderStore.replace(settings)
        runBlocking { ReminderPrefs.markPeriodSent(context, "") }
    }

    @After
    fun tearDown() {
        manager.cancelAll()
        ReminderScheduler.cancelAll(context)
    }

    @Test
    fun headsUpDayNotifiesOnceAndStaysQuietOnASecondRun() {
        baselineSoPredictedIs(daysAhead = 2)

        // Diagnostics kept in the test: if this reminder ever goes quiet, these say which link broke.
        assertNotNull("no baseline in the profile", com.athaura.app.data.local.LocalProfileStore.profile.value.lastPeriodStart)
        assertTrue("reminder disabled in settings", ReminderStore.settings.value.periodEnabled)
        assertEquals(2, ReminderStore.settings.value.periodDaysBefore)
        assertTrue("no notification permission", ReminderScheduler.canNotify(context))
        assertTrue(
            "notifications disabled at app level",
            androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        )

        runWorker()
        assertEquals("Period expected in 2 days", titleOf(1002))

        // A second pass on the same day (reboot, settings touch) must not repeat itself.
        manager.cancelAll()
        runWorker()
        assertNull("the marker did not stop a repeat", titleOf(1002))
    }

    @Test
    fun thePredictedDayGetsItsOwnNotice() {
        baselineSoPredictedIs(daysAhead = 0)

        runWorker()
        assertEquals("Your period is expected today", titleOf(1002))
    }

    @Test
    fun nothingIsSentOnTheDaysBetweenTheTwo() {
        // H-1 used to be inside an open window: this is the nagging that was removed.
        baselineSoPredictedIs(daysAhead = 1)
        runWorker()
        assertNull(titleOf(1002))
    }

    @Test
    fun farAwayDatesStaySilent() {
        baselineSoPredictedIs(daysAhead = 5)
        runWorker()
        assertNull(titleOf(1002))
    }

    /** Sets the last period start so the next prediction lands [daysAhead] days from today. */
    private fun baselineSoPredictedIs(daysAhead: Int) {
        TestSeed.setBaseline(email, daysAgo = cycleLength - daysAhead)
    }

    private fun runWorker() {
        val worker = TestListenableWorkerBuilder<PeriodReminderWorker>(context).build()
        val result = runBlocking { worker.doWork() }
        assertEquals(ListenableWorker.Result.success(), result)
    }

    private fun titleOf(id: Int, timeoutMs: Long = 3_000): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            manager.activeNotifications.firstOrNull { it.id == id }?.let {
                return it.notification.extras.getCharSequence("android.title")?.toString()
            }
            Thread.sleep(50)
        }
        return null
    }

    private fun grantNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            return
        }
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("pm grant ${context.packageName} $permission")
            .close()
        val deadline = System.currentTimeMillis() + 4_000
        while (System.currentTimeMillis() < deadline && !ReminderScheduler.canNotify(context)) {
            Thread.sleep(100)
        }
        assertNotNull("POST_NOTIFICATIONS never took effect", manager)
    }
}
