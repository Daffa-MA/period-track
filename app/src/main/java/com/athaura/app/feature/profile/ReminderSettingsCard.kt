package com.athaura.app.feature.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.athaura.app.R
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.ui.AppSnackbar
import com.athaura.app.data.reminders.ReminderPrefs
import com.athaura.app.data.reminders.ReminderScheduler
import com.athaura.app.data.reminders.ReminderSettings
import com.athaura.app.data.reminders.ReminderStore
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Spacing
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettingsCard(hasCycleSetup: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by ReminderStore.settings.collectAsState()
    var permissionGranted by remember { mutableStateOf(ReminderScheduler.canNotify(context)) }
    var showTimePicker by remember { mutableStateOf(false) }
    // Which toggle asked for the permission, so granting it finishes that action instead of
    // leaving the switch off and the user tapping twice.
    var pendingDaily by remember { mutableStateOf(false) }
    var pendingPeriod by remember { mutableStateOf(false) }

    fun persist(next: ReminderSettings) {
        // Update the in-memory store first: the card reads it, so without this the switch and
        // its subtitle kept showing the old value until the next cold start.
        ReminderStore.replace(next)
        scope.launch {
            ReminderPrefs.save(context, next)
            ReminderScheduler.apply(context, next)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) {
            val current = ReminderStore.settings.value
            val next = current.copy(
                dailyLogEnabled = current.dailyLogEnabled || pendingDaily,
                periodEnabled = current.periodEnabled || pendingPeriod
            )
            scope.launch {
                ReminderPrefs.save(context, next)
                ReminderScheduler.apply(context, next)
            }
            pendingDaily = false
            pendingPeriod = false
        } else {
            scope.launch {
                AppSnackbar.hostState.showSnackbar(
                    "Notifications are blocked. Enable them in Android settings."
                )
            }
        }
    }

    fun permissionMissing(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionGranted

    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ToggleRow(
                title = "Daily log reminder",
                subtitle = if (settings.dailyLogEnabled) {
                    "Every day at ${formatTime(settings.dailyHour, settings.dailyMinute)}"
                } else {
                    "One nudge a day, only if you have not logged yet"
                },
                checked = settings.dailyLogEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && permissionMissing()) {
                        pendingDaily = true
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        persist(settings.copy(dailyLogEnabled = enabled))
                    }
                }
            )

            if (settings.dailyLogEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Change reminder time") { showTimePicker = true }
                        .padding(vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reminder time",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.ink()
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = formatTime(settings.dailyHour, settings.dailyMinute),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Palette.roseInk()
                    )
                }
            }

            HorizontalDivider(color = Palette.hairline())

            ToggleRow(
                title = "Period reminder",
                subtitle = when {
                    !hasCycleSetup -> "Add your last period first, so the date is not a guess"
                    settings.periodEnabled ->
                        "${settings.periodDaysBefore} ${if (settings.periodDaysBefore == 1) "day" else "days"} before the estimate, from your own cycle length"
                    else -> "A heads-up on the estimate, never a certainty"
                },
                checked = settings.periodEnabled && hasCycleSetup,
                enabled = hasCycleSetup,
                onCheckedChange = { enabled ->
                    if (enabled && permissionMissing()) {
                        pendingPeriod = true
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        persist(settings.copy(periodEnabled = enabled))
                    }
                }
            )

            if (settings.periodEnabled && hasCycleSetup) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Days before",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.ink()
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    StepperButton(
                        iconRes = R.drawable.ic_minus,
                        label = "Fewer days before",
                        enabled = settings.periodDaysBefore > 1
                    ) {
                        persist(settings.copy(periodDaysBefore = settings.periodDaysBefore - 1))
                    }
                    Text(
                        text = "${settings.periodDaysBefore}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Palette.ink(),
                        modifier = Modifier.padding(horizontal = Spacing.md)
                    )
                    StepperButton(
                        iconRes = R.drawable.ic_plus,
                        label = "More days before",
                        enabled = settings.periodDaysBefore < 7
                    ) {
                        persist(settings.copy(periodDaysBefore = settings.periodDaysBefore + 1))
                    }
                }
            }

            HorizontalDivider(color = Palette.hairline())

            ToggleRow(
                title = "Discreet notifications",
                subtitle = "Hides cycle words from the notification text",
                checked = settings.discreet,
                onCheckedChange = { on -> persist(settings.copy(discreet = on)) }
            )

            // Both reminders exist, so both can be sampled — otherwise the period one is a
            // promise the user cannot check until the day arrives.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bell),
                    contentDescription = null,
                    tint = Palette.roseInk(),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = "Preview",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.ink(),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                PreviewChip("Daily", onClickLabel = "Preview the daily reminder") {
                    if (permissionMissing()) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        com.athaura.app.data.reminders.sendTestNotification(
                            context,
                            settings.discreet,
                            com.athaura.app.data.reminders.TestNotificationKind.DailyLog
                        )
                    }
                }
                Spacer(modifier = Modifier.width(Spacing.sm))
                PreviewChip("Period", onClickLabel = "Preview the period reminder") {
                    if (permissionMissing()) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        com.athaura.app.data.reminders.sendTestNotification(
                            context,
                            settings.discreet,
                            com.athaura.app.data.reminders.TestNotificationKind.Period
                        )
                    }
                }
            }

            if (!permissionGranted) {
                Text(
                    text = "Android can block notifications without telling the app. If nothing arrives, check Settings → Apps → Athaura → Notifications.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = settings.dailyHour,
            initialMinute = settings.dailyMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    showTimePicker = false
                    persist(settings.copy(dailyHour = state.hour, dailyMinute = state.minute))
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

/** Small pill for the two preview choices. */
@Composable
private fun PreviewChip(label: String, onClickLabel: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Palette.roseFaint())
            .clickable(onClickLabel = onClickLabel, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Palette.roseInk(),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    // The whole row toggles, not just the switch: a text-only hit area is a small target and
    // tapping the label looked like nothing happened.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                onClickLabel = if (checked) "Turn $title off" else "Turn $title on"
            ) { onCheckedChange(!checked) }
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) Palette.ink() else Palette.inkMuted(),
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Switch(
            checked = checked,
            onCheckedChange = null, // the row owns the click; two handlers would fire twice
            enabled = enabled
        )
    }
}

@Composable
private fun StepperButton(
    iconRes: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(
                if (enabled) Palette.roseFaint() else Palette.hairline(),
                CircleShape
            )
            .clickable(
                enabled = enabled,
                onClickLabel = label,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (enabled) Palette.roseInk() else Palette.inkSoft(),
            modifier = Modifier.size(14.dp)
        )
    }
}

private fun formatTime(hour: Int, minute: Int): String =
    String.format("%02d:%02d", hour, minute)
