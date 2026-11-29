package com.athaura.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.data.cloud.CloudSync
import com.athaura.app.data.local.Persistence
import com.athaura.app.data.reminders.ReminderPrefs
import com.athaura.app.data.reminders.ReminderScheduler
import com.athaura.app.data.reminders.ReminderStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.runBlocking
import com.athaura.app.ui.theme.AthauraTheme

class MainActivity : ComponentActivity() {
    /** Set when a reminder notification is tapped, true until the Log screen has been opened. */
    private val openLogRequest = androidx.compose.runtime.mutableStateOf(false)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(com.athaura.app.data.reminders.EXTRA_OPEN_LOG, false)) {
            openLogRequest.value = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Small preferences read; doing it before the first frame avoids a flash of empty state.
        runBlocking {
            // Session first: the on-disk data is scoped per account, so we need the email.
            val email = LocalAuthRepository.restore(applicationContext)
            // Key names used to spell the email out; move every account, not only this one.
            Persistence.migrateAllKeyNames(
                applicationContext,
                LocalAuthRepository.accounts().map { it.email }
            )
            Persistence.hydrate(applicationContext, email)
            ReminderPrefs.load(applicationContext)
            com.athaura.app.data.plus.PlusEntitlement.load(applicationContext)
        }
        // Re-apply on every cold start: the system can drop work after an update or a reboot.
        ReminderScheduler.apply(applicationContext, ReminderStore.settings.value)
        Persistence.startAutoSave(applicationContext, lifecycleScope)
        // Prices and an existing subscription are re-read on every launch: Play stays the source of
        // truth, so a refund or expiry drops back to free without a reinstall.
        lifecycleScope.launch {
            withTimeoutOrNull(9_000) {
                com.athaura.app.data.billing.BillingRepository.refresh(applicationContext)
            }
        }
        CloudSync.startAutoSync(applicationContext, lifecycleScope)
        openLogRequest.value =
            intent?.getBooleanExtra(com.athaura.app.data.reminders.EXTRA_OPEN_LOG, false) == true
        setContent {
            AthauraTheme {
                AthauraRoot(openLogOnStart = openLogRequest)
            }
        }
    }
}