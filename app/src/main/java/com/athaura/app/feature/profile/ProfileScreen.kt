package com.athaura.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.athaura.app.ui.theme.Palette
import com.athaura.app.R
import com.athaura.app.core.components.AnimatedAthauraCard
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.SectionHeader
import com.athaura.app.core.ui.AppSnackbar
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.ui.theme.CardBorder
import com.athaura.app.ui.theme.LavenderInk
import com.athaura.app.ui.theme.LavenderLight
import com.athaura.app.ui.theme.Plum
import com.athaura.app.ui.theme.PlumMuted
import com.athaura.app.ui.theme.RoseFaint
import com.athaura.app.ui.theme.RoseInk
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.ui.theme.Spacing
import com.athaura.app.ui.theme.ThemeController
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onOpenEducation: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val session by LocalAuthRepository.session.collectAsState()
    val scope = rememberCoroutineScope()

    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCycleDialog by remember { mutableStateOf(false) }
    var showLastPeriodDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showSwitchDialog by remember { mutableStateOf<String?>(null) }

    // Switching rebuilds the whole screen tree, so no ViewModel keeps the previous account's data.
    // The signal is consumed before recreating: the ViewModel survives the recreation, so a flag
    // left set would fire recreate() again on every rebuild and cancel the cards' entrance
    // animations, leaving blank sections where the animated cards should be.
    val switchedTo = uiState.switchedTo
    if (switchedTo != null) {
        val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
        androidx.compose.runtime.LaunchedEffect(switchedTo) {
            viewModel.onSwitchHandled()
            activity?.recreate()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.saveAvatar(uri) }

    if (showRenameDialog) {
        RenameDialog(
            current = uiState.name,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.rename(newName)
                showRenameDialog = false
            }
        )
    }

    if (showLastPeriodDialog) {
        LastPeriodDialog(
            initial = uiState.lastPeriodStart,
            onDismiss = { showLastPeriodDialog = false },
            onConfirm = { date ->
                viewModel.setLastPeriodStart(date)
                showLastPeriodDialog = false
                scope.launch { AppSnackbar.hostState.showSnackbar("Cycle dates recalculated") }
            }
        )
    }

    if (showCycleDialog) {
        CycleSettingsDialog(
            cycleLength = uiState.cycleLength,
            periodDuration = uiState.periodDuration,
            onDismiss = { showCycleDialog = false },
            onConfirm = { length, duration ->
                viewModel.setCycleLength(length)
                viewModel.setPeriodDuration(duration)
                showCycleDialog = false
            }
        )
    }

    showSwitchDialog?.let { email ->
        AlertDialog(
            onDismissRequest = { showSwitchDialog = null },
            title = { Text("Switch account?") },
            text = {
                Text(
                    "You will move to $email. Entries, bookmarks and cycle settings stay separate per account."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = email
                    showSwitchDialog = null
                    viewModel.switchAccount(target)
                }) { Text("Switch") }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchDialog = null }) { Text("Cancel") }
            }
        )
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            error = uiState.passwordError,
            onDismiss = {
                showPasswordDialog = false
                viewModel.consumePasswordResult()
            },
            onSubmit = { current, next -> viewModel.changePassword(current, next) }
        )
    }

    uiState.passwordMessage?.let { message ->
        androidx.compose.runtime.LaunchedEffect(message) {
            AppSnackbar.hostState.showSnackbar(message)
            viewModel.consumePasswordResult()
            if (message == "Password changed.") showPasswordDialog = false
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete all logs?") },
            text = {
                Text(
                    "Every daily log stored on this device will be deleted. " +
                        "This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    LocalTrackingStore.clear()
                    showDeleteDialog = false
                    scope.launch { AppSnackbar.hostState.showSnackbar("Local logs deleted") }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    uiState.lastExportPath?.let { path ->
        AppSnackbar.hostState.let { state ->
            androidx.compose.runtime.LaunchedEffect(path) {
                state.showSnackbar("CSV saved: $path")
                viewModel.consumeExportResult()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.md,
            bottom = Spacing.xxl
        )
    ) {
        item {
            ProfileHeader(
                name = uiState.name,
                daysLogged = uiState.daysLogged,
                avatarPath = uiState.avatarPath,
                onEditName = { showRenameDialog = true },
                onPickPhoto = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        }

        item { SectionHeader("Your data") }

        item {
            ProfileInfoCard(
                daysLogged = uiState.daysLogged,
                trackingSince = uiState.trackingSince?.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
            )
        }

        item { SectionHeader("Cycle baseline") }

        item {
            CycleSettingsCard(
                cycleLength = uiState.cycleLength,
                periodDuration = uiState.periodDuration,
                lastPeriodStart = uiState.lastPeriodStart,
                onEdit = { showCycleDialog = true },
                onEditLastPeriod = { showLastPeriodDialog = true }
            )
        }

        item { SectionHeader("Accounts on this phone") }

        item {
            AccountsCard(
                accounts = uiState.accounts,
                activeEmail = session?.email,
                onSwitch = { showSwitchDialog = it },
                onAdd = { viewModel.logout() }
            )
        }

        item { SectionHeader("Account") }

        item {
            AccountCard(
                email = session?.email ?: "",
                hasPhoto = uiState.avatarPath != null,
                onChangePassword = { showPasswordDialog = true },
                onRemovePhoto = { viewModel.removeAvatar() },
                onLogout = { viewModel.logout() }
            )
        }

        item { SectionHeader("Reminders") }

        item { ReminderSettingsCard(hasCycleSetup = uiState.lastPeriodStart != null) }

        item { SectionHeader("Preferences") }

        item {
            PreferencesCard(
                isDarkMode = ThemeController.darkOverride ?: isSystemInDarkTheme(),
                onToggleDark = { ThemeController.setDark(it) }
            )
        }

        item { SectionHeader("Help") }

        item { HelpCard(onOpenEducation = onOpenEducation) }

        item { SectionHeader("Privacy") }

        item { PrivacyCard() }


        item { SectionHeader("About") }

        item { AboutCard(version = appVersion()) }

        item { SectionHeader("Data") }

        item {
            DataActionsCard(
                onExport = {
                    if (uiState.daysLogged == 0) {
                        scope.launch {
                            AppSnackbar.hostState.showSnackbar("Nothing to export yet")
                        }
                    } else {
                        viewModel.exportData()
                    }
                },
                onDeleteRequest = { showDeleteDialog = true }
            )
        }

        item {
            Box(modifier = Modifier.padding(vertical = Spacing.xl))
        }
    }
}

@Composable
private fun ProfileHeader(
    name: String,
    daysLogged: Int,
    avatarPath: String?,
    onEditName: () -> Unit,
    onPickPhoto: () -> Unit
) {
    AnimatedAthauraCard(delayMs = 0) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Avatar(
                name = name,
                avatarPath = avatarPath,
                size = 56.dp,
                onClick = onPickPhoto
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Palette.ink()
                )
                Text(
                    text = if (daysLogged == 0) {
                        "No entries yet"
                    } else {
                        "$daysLogged ${if (daysLogged == 1) "day" else "days"} logged on this device"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Palette.roseFaint())
                    .clickable(onClickLabel = "Edit name", onClick = onEditName),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_pencil),
                    contentDescription = "Edit profile name",
                    tint = Palette.roseInk(),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileInfoCard(daysLogged: Int, trackingSince: String?) {
    AnimatedAthauraCard(delayMs = 100) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoItem("Days logged", daysLogged.toString())
            InfoItem("Tracking since", trackingSince ?: "Not started yet")
            InfoItem(
                "Storage",
                if (com.athaura.app.data.cloud.CloudSync.backupActive()) {
                    "This device + your Google account"
                } else {
                    "On this device only"
                }
            )
        }
    }
}

@Composable
private fun CycleSettingsCard(
    cycleLength: Int,
    periodDuration: Int,
    lastPeriodStart: LocalDate?,
    onEdit: () -> Unit,
    onEditLastPeriod: () -> Unit
) {
    AnimatedAthauraCard(delayMs = 200) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditLastPeriod),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last period started",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = lastPeriodStart?.format(ProfileDate) ?: "Not set",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lastPeriodStart == null) Palette.roseInk() else Palette.ink()
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar),
                        contentDescription = "Change last period date",
                        tint = Palette.inkMuted(),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (lastPeriodStart == null) {
                Text(
                    text = "Add it so cycle day, phase and predictions stop using a placeholder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Palette.hairline())
            )
            InfoItem("Cycle length", "$cycleLength days")
            InfoItem("Period length", "$periodDuration days")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Edit cycle baseline", onClick = onEdit)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Edit cycle baseline",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.roseInk(),
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    painter = painterResource(R.drawable.ic_nav_arrow_right),
                    contentDescription = null,
                    tint = Palette.roseInk(),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HelpCard(onOpenEducation: () -> Unit) {
    AthauraCard(onClick = onOpenEducation) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Palette.surfacePink(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_notes),
                    contentDescription = null,
                    tint = Palette.roseInk(),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Learn about your cycle",
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.ink()
                )
                Text(
                    text = "Phases, pain, PMS and when to see a clinician",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_nav_arrow_right),
                contentDescription = "Open library",
                tint = Palette.inkMuted(),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** Version straight from the installed package: no generated BuildConfig needed. */
@Composable
private fun appVersion(): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }
}

@Composable
private fun AccountCard(
    email: String,
    hasPhoto: Boolean,
    onChangePassword: () -> Unit,
    onRemovePhoto: () -> Unit,
    onLogout: () -> Unit
) {
    AnimatedAthauraCard(delayMs = 250) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Signed in",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = email.ifBlank { "Local account" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClickLabel = "Log out", onClick = onLogout)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Log out",
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.roseInk()
                    )
                }
            }

            androidx.compose.material3.HorizontalDivider(color = Palette.hairline())

            AccountActionRow(label = "Change password", onClick = onChangePassword)

            if (hasPhoto) {
                AccountActionRow(label = "Remove photo", onClick = onRemovePhoto)
            }
        }
    }
}

@Composable
private fun PreferencesCard(
    isDarkMode: Boolean,
    onToggleDark: (Boolean) -> Unit
) {
    AnimatedAthauraCard(delayMs = 300) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dark mode",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Applies immediately across the app",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Switch(
                checked = isDarkMode,
                onCheckedChange = onToggleDark,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Palette.roseInk(),
                    checkedBorderColor = Palette.roseInk(),
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Palette.inkMuted()
                )
            )
        }
    }
}

@Composable
private fun DataActionsCard(
    onExport: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    AnimatedAthauraCard(delayMs = 400) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Export logs as CSV", onClick = onExport)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export data",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "CSV file in app storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_nav_arrow_right),
                    contentDescription = null,
                    tint = Palette.inkMuted(),
                    modifier = Modifier.size(16.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(Palette.cardBorder(), RoundedCornerShape(0.5.dp))
                    .size(width = 1.dp, height = 1.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Delete all logs", onClick = onDeleteRequest)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Delete all logs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Removes every entry on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(if (current == "Guest") "" else current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your name") },
        text = {
            TextField(
                value = value,
                onValueChange = { value = it.take(24) },
                singleLine = true,
                placeholder = { Text("How should we call you?") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.ifBlank { "Guest" }) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CycleSettingsDialog(
    cycleLength: Int,
    periodDuration: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var length by remember { mutableStateOf(cycleLength) }
    var duration by remember { mutableStateOf(periodDuration) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cycle baseline") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StepperRow(
                    label = "Cycle length",
                    value = length,
                    range = 21..40,
                    onChange = { length = it }
                )
                StepperRow(
                    label = "Period length",
                    value = duration,
                    range = 1..10,
                    onChange = { duration = it }
                )
                Text(
                    text = "These values drive the cycle ring and predictions. " +
                        "Changing them updates Home immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(length, duration) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.ink()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StepButton(
                icon = R.drawable.ic_nav_arrow_left,
                label = "Decrease $label",
                enabled = value > range.first,
                onClick = { onChange(value - 1) }
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium,
                color = Palette.ink(),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            StepButton(
                icon = R.drawable.ic_nav_arrow_right,
                label = "Increase $label",
                enabled = value < range.last,
                onClick = { onChange(value + 1) }
            )
        }
    }
}

@Composable
private fun StepButton(
    icon: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (enabled) Palette.roseFaint() else Palette.roseFaint().copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = if (enabled) Palette.roseInk() else Palette.inkMuted().copy(alpha = 0.5f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun InfoItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.inkMuted()
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Palette.ink()
        )
    }
}

private val ProfileDate = DateTimeFormatter.ofPattern("d MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LastPeriodDialog(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today)
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
        selectableDates = object : SelectableDates {
            // A future start date would make the cycle maths lie, so it is not selectable.
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= today.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onConfirm(LocalDate.ofEpochDay(millis / 86_400_000L))
                    } else {
                        onDismiss()
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(
            state = state,
            title = {
                Text(
                    text = "First day of your last period",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}
