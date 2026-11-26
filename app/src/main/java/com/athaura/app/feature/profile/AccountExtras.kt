package com.athaura.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.athaura.app.R
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.SecondaryButton
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing

@Composable
fun ChangePasswordDialog(
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (current: String, new: String) -> Unit
) {
    var current by rememberSaveable { mutableStateOf("") }
    var next by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = "Only the hash is stored on this phone, so the current password is needed to confirm it is you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
                PasswordField("Current password", current) { current = it }
                PasswordField("New password", next) { next = it }
                PasswordField("Repeat new password", confirm) { confirm = it }
                val message = localError ?: error
                if (message != null) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.roseInk()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                localError = when {
                    current.isBlank() -> "Enter your current password."
                    next.length < 8 -> "Use at least 8 characters."
                    !next.any { it.isLetter() } || !next.any { it.isDigit() } ->
                        "Mix letters and numbers."
                    next != confirm -> "The new passwords do not match."
                    else -> null
                }
                if (localError == null) onSubmit(current, next)
            }) { Text("Change") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Palette.roseInk(),
            unfocusedIndicatorColor = Palette.cardBorder()
        ),
        textStyle = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun PrivacyCard() {
    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = "Everything stays on this phone",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.ink(),
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Entries, bookmarks and your account live in this app's private storage. Each account sees only its own data.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
            Text(
                text = "Signing in with Google backs this phone up without any extra steps: only your cycle settings, daily entries and saved articles are copied, and only your own account can read them. Log out on this phone and the cloud copy stops too.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
            CloudCopyStatusLine()
            Text(
                text = "A phone backup can include app data if Android backup is enabled for this device.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )

        }
    }
}

@Composable
fun AboutCard(version: String) {
    var openFaq by remember { mutableStateOf<String?>(null) }

    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Palette.roseFaint(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_leaf),
                        contentDescription = null,
                        tint = Palette.roseInk(),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.md))
                Column {
                    Text(
                        text = "Athaura",
                        style = MaterialTheme.typography.titleMedium,
                        color = Palette.ink()
                    )
                    Text(
                        text = "Version $version · on-device storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
            }

            HorizontalDivider(color = Palette.hairline())

            FaqRow(
                question = "Where is my data?",
                answer = "In this app's private folder on this phone. If you sign in with Google, a copy also goes to your own private cloud space, which only your account can read.",
                expanded = openFaq == "where",
                onToggle = { openFaq = if (openFaq == "where") null else "where" }
            )
            FaqRow(
                question = "Why is there no password reset email?",
                answer = "There is no server to send one. Only a hash of your password is stored, so it cannot be read back. If you forget it, the account has to be deleted and recreated.",
                expanded = openFaq == "reset",
                onToggle = { openFaq = if (openFaq == "reset") null else "reset" }
            )
            FaqRow(
                question = "How accurate are the predictions?",
                answer = "They come from the cycle length you entered and the first day of your last period. They are estimates, they shift with real cycles, and they are never a form of contraception.",
                expanded = openFaq == "accuracy",
                onToggle = { openFaq = if (openFaq == "accuracy") null else "accuracy" }
            )
            FaqRow(
                question = "Where do I get help?",
                answer = "This build has no support channel or cloud account. For medical questions, contact a clinician rather than an app.",
                expanded = openFaq == "help",
                onToggle = { openFaq = if (openFaq == "help") null else "help" }
            )
        }
    }
}

@Composable
private fun FaqRow(question: String, answer: String, expanded: Boolean, onToggle: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (expanded) "Hide answer" else "Show answer", onClick = onToggle)
                .padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = question,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.ink(),
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(
                    if (expanded) R.drawable.ic_minus else R.drawable.ic_plus
                ),
                contentDescription = null,
                tint = Palette.inkMuted(),
                modifier = Modifier.size(12.dp)
            )
        }
        if (expanded) {
            Text(
                text = answer,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted(),
                modifier = Modifier.padding(bottom = Spacing.sm)
            )
        }
    }
}

/** Row used in the account card: label, optional trailing hint, min 48dp high. */
@Composable
fun AccountActionRow(
    label: String,
    hint: String? = null,
    onClick: () -> Unit,
    danger: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (danger) Palette.roseInk() else Palette.ink(),
            fontWeight = if (danger) FontWeight.SemiBold else FontWeight.Normal
        )
        Spacer(modifier = Modifier.weight(1f))
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

/** Placeholder-free avatar: shows the stored photo, or the first letter of the name. */
@Composable
fun Avatar(name: String, avatarPath: String?, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .background(Palette.lavenderLight(), CircleShape)
            .clickable(onClickLabel = "Change profile photo", onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (avatarPath != null) {
            coil.compose.AsyncImage(
                model = java.io.File(avatarPath),
                contentDescription = "Profile photo",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .background(Palette.lavenderLight(), CircleShape)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = Palette.lavenderInk()
            )
        }
    }
}

@Composable
fun RemovePhotoRow(onRemove: () -> Unit) {
    SecondaryButton(text = "Remove photo", onClick = onRemove)
}

/**
 * Every account that lives on this phone. Switching opens that account's own entries; the
 * password is not asked again because the device itself is the boundary.
 */
/**
 * One card for the phone's accounts and the actions on them.
 *
 * The screen used to have two sections — "Accounts on this phone" and "Account" — that showed the
 * same signed-in email twice and offered "Log out" in one place and "Add another account (signs you
 * out first)" in the other. Google's own switcher, and the common pattern in Netflix/Instagram/
 * Slack settings, is a single list: the active account first, the others to switch to, then the
 * actions. That is what this is.
 */
@Composable
fun AccountSectionCard(
    accounts: List<com.athaura.app.data.auth.AuthUser>,
    activeEmail: String?,
    hasPhoto: Boolean,
    onChangePassword: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onLogout: () -> Unit
) {
    val active = accounts.firstOrNull { it.email.equals(activeEmail, true) }
    val others = accounts.filterNot { it.email.equals(activeEmail, true) }

    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            active?.let { account ->
                AccountRow(
                    account = account,
                    isActive = true,
                    trailing = "Current",
                    onClick = null
                )
            }

            others.forEach { account ->
                AccountRow(
                    account = account,
                    isActive = false,
                    trailing = "Switch",
                    onClick = { onSwitch(account.email) }
                )
            }

            HorizontalDivider(color = Palette.hairline(), modifier = Modifier.padding(vertical = Spacing.xs))

            AccountActionRow(label = "Add another account", hint = "signs you out first", onClick = onAdd)
            AccountActionRow(label = "Change password", onClick = onChangePassword)
            if (hasPhoto) {
                AccountActionRow(label = "Remove photo", onClick = onRemovePhoto)
            }
            AccountActionRow(label = "Log out", onClick = onLogout, danger = true)
        }
    }
}

@Composable
private fun AccountRow(
    account: com.athaura.app.data.auth.AuthUser,
    isActive: Boolean,
    trailing: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = "Switch to ${account.name}", onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    if (isActive) Palette.roseFaint() else Palette.surfaceLavender(),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = account.name.take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isActive) Palette.roseInk() else Palette.lavenderInk()
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.ink(),
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
            )
            Text(
                text = account.email,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
        if (isActive) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(Palette.roseFaint())
                    .padding(horizontal = Spacing.sm, vertical = 3.dp)
            ) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.roseInk(),
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = Palette.roseInk(),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * One honest line about the cloud copy. With no screen of its own, a silent failure would leave
 * the user believing their entries are safe in the cloud when they are not.
 */
@Composable
private fun CloudCopyStatusLine() {
    if (!com.athaura.app.data.cloud.CloudSync.isConfigured(
            androidx.compose.ui.platform.LocalContext.current
        )
    ) {
        return
    }
    val cloud by com.athaura.app.data.cloud.CloudSync.state.collectAsState()
    val session by com.athaura.app.data.auth.LocalAuthRepository.session.collectAsState()
    val phoneEmail = session?.email

    fun when_(millis: Long?): String {
        if (millis == null) return ""
        val age = System.currentTimeMillis() - millis
        // "0 minutes ago" reads like a bug; under a minute the honest phrase is "just now".
        if (age < 60_000) return "just now"
        return android.text.format.DateUtils.getRelativeTimeSpanString(
            millis,
            System.currentTimeMillis(),
            android.text.format.DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    val text = when {
        cloud.signedInEmail == null ->
            "Cloud copy is off. Your entries live on this phone only."
        phoneEmail != null && !cloud.signedInEmail.equals(phoneEmail, true) ->
            "Cloud copy paused: signed in as ${cloud.signedInEmail}, but ${phoneEmail} is open on this phone."
        cloud.lastFailureMillis != null &&
            (cloud.lastSyncMillis == null || cloud.lastFailureMillis!! > cloud.lastSyncMillis!!) ->
            "Last backup attempt failed ${when_(cloud.lastFailureMillis)}. Your entries are safe on this phone."
        cloud.lastSyncMillis != null -> "Last backed up ${when_(cloud.lastSyncMillis)}."
        else -> "Cloud copy is on. Nothing has been copied yet."
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (cloud.lastFailureMillis != null) Palette.roseInk() else Palette.inkMuted()
    )
}
