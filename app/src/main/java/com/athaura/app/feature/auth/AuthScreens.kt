package com.athaura.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.athaura.app.R
import com.athaura.app.core.components.Flower
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.core.components.SecondaryButton
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing

@Composable
internal fun WelcomeScreen(
    hasAccount: Boolean,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onForgot: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.xl)
                .padding(top = 56.dp),
            verticalArrangement = Arrangement.Center
        ) {
            HeroArt()
            Spacer(Modifier.height(Spacing.xl))

            Text(
                text = "Your cycle,\nin your own words.",
                style = MaterialTheme.typography.displaySmall,
                color = Palette.ink()
            )
            Spacer(Modifier.height(Spacing.md))
            Text(
                text = "Log how you actually feel, see the pattern behind it, " +
                    "and keep every entry on this device.",
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.inkMuted()
            )

            Spacer(Modifier.height(Spacing.xl))
            PrimaryButton(
                text = if (hasAccount) "Log in" else "Create account",
                onClick = if (hasAccount) onLogin else onRegister
            )
            Spacer(Modifier.height(Spacing.sm))
            if (hasAccount) {
                // One account per device, so a second "create" button would be a dead end.
                AuthSwitch("Forgot your password?", "Get help", onForgot)
            } else {
                SecondaryButton(text = "I already have an account", onClick = onLogin)
            }

            Spacer(Modifier.height(Spacing.lg))
            PrivacyNote(
                "Your entries stay on this phone. Sign in with Google to keep a cloud copy " +
                    "that only your account can read."
            )
            Spacer(Modifier.height(Spacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                ValueChip("Cycle phase", R.drawable.ic_leaf)
                ValueChip("Daily log", R.drawable.ic_notes)
                ValueChip("Patterns", R.drawable.ic_sparks)
            }
        }

        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = Spacing.xl, top = Spacing.sm)
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandMark(size = 34.dp)
            Spacer(Modifier.size(Spacing.sm))
            Text(
                text = "ATHAURA",
                style = MaterialTheme.typography.labelLarge,
                color = Palette.ink(),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HeroArt() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(196.dp)
                .background(Palette.roseFaint(), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(150.dp)
                .background(Palette.surfacePink(), CircleShape)
        )
        Flower(size = 96.dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 42.dp, top = 18.dp)
                .size(14.dp)
                .background(Palette.lavenderLight(), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 54.dp, bottom = 26.dp)
                .size(9.dp)
                .background(Palette.roseInk(), CircleShape)
        )
    }
}

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(Palette.roseFaint(), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Flower(size = size * 0.72f)
    }
}

@Composable
private fun ValueChip(label: String, icon: Int) {
    Row(
        modifier = Modifier
            .background(Palette.surfaceLavender(), RoundedCornerShape(Radius.sm))
            .padding(horizontal = Spacing.sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Palette.lavenderInk(),
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Palette.lavenderInk()
        )
    }
}

@Composable
internal fun RegisterScreen(
    uiState: AuthUiState,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onGoLogin: () -> Unit
) {
    AuthScaffold(
        eyebrow = "Create account",
        title = "Let's set up your space",
        subtitle = "This account lives on this phone. Signing in with Google adds a private " +
            "cloud copy only you can read.",
        onBack = onBack
    ) {
        uiState.error?.let { AuthErrorBanner(it) }

        if (uiState.accounts.isNotEmpty()) {
            VoiceNote(
                "This phone already has ${uiState.accounts.size} " +
                    if (uiState.accounts.size == 1) {
                        "account. The new one starts empty and keeps its own entries."
                    } else {
                        "accounts. The new one starts empty and keeps its own entries."
                    }
            )
            Spacer(Modifier.height(Spacing.md))
        }

        AuthField(
            label = "Name",
            value = uiState.name,
            onValueChange = onName,
            error = uiState.fieldErrors[AuthField.Name],
            placeholder = "What should we call you?",
            capitalization = KeyboardCapitalization.Words
        )
        AuthField(
            label = "Email",
            value = uiState.email,
            onValueChange = onEmail,
            error = uiState.fieldErrors[AuthField.Email],
            placeholder = "you@example.com",
            keyboardType = KeyboardType.Email
        )
        AuthField(
            label = "Password",
            value = uiState.password,
            onValueChange = onPassword,
            error = uiState.fieldErrors[AuthField.Password],
            placeholder = "8+ characters, letters and numbers",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            passwordVisible = uiState.passwordVisible,
            onTogglePassword = onTogglePassword
        )
        AuthField(
            label = "Confirm password",
            value = uiState.confirm,
            onValueChange = onConfirm,
            error = uiState.fieldErrors[AuthField.Confirm],
            placeholder = "Type it again",
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            isPassword = true,
            passwordVisible = uiState.passwordVisible,
            onTogglePassword = onTogglePassword
        )

        Spacer(Modifier.height(Spacing.sm))
        AuthSubmitButton(
            label = "Create account",
            loading = uiState.isLoading,
            enabled = uiState.canSubmit,
            onClick = onSubmit
        )
        Spacer(Modifier.height(Spacing.lg))
        AuthSwitch("Already have an account?", "Log in", onGoLogin)
        Spacer(Modifier.height(Spacing.xl))
        PrivacyNote("Password is hashed on this device. We cannot email you a reset link.")
    }
}

@Composable
internal fun LoginScreen(
    uiState: AuthUiState,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onGoRegister: () -> Unit,
    onForgot: () -> Unit,
    onSwitchAccount: (String) -> Unit = {},
    googleAvailable: Boolean = false,
    onGoogleSignIn: () -> Unit = {}
) {
    AuthScaffold(
        eyebrow = "Welcome back",
        title = "Log in",
        subtitle = "Pick up where you left off.",
        onBack = onBack
    ) {
        uiState.error?.let { AuthErrorBanner(it) }

        if (uiState.accounts.isNotEmpty()) {
            AccountPicker(
                accounts = uiState.accounts,
                onSwitch = onSwitchAccount
            )
            Spacer(Modifier.height(Spacing.lg))
        }

        AuthField(
            label = "Email",
            value = uiState.email,
            onValueChange = onEmail,
            error = uiState.fieldErrors[AuthField.Email],
            placeholder = "you@example.com",
            keyboardType = KeyboardType.Email
        )
        AuthField(
            label = "Password",
            value = uiState.password,
            onValueChange = onPassword,
            error = uiState.fieldErrors[AuthField.Password],
            placeholder = "Your password",
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            isPassword = true,
            passwordVisible = uiState.passwordVisible,
            onTogglePassword = onTogglePassword
        )

        Text(
            text = "Forgot password?",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.roseInk(),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Spacing.md)
                .clickableRow(onForgot),
            textAlign = TextAlign.End
        )

        AuthSubmitButton(
            label = "Log in",
            loading = uiState.isLoading,
            enabled = uiState.canSubmit,
            onClick = onSubmit
        )

        if (googleAvailable) {
            Spacer(Modifier.height(Spacing.md))
            AuthOrDivider()
            Spacer(Modifier.height(Spacing.md))
            AuthGoogleButton(
                loading = uiState.isLoading,
                onClick = onGoogleSignIn
            )
        }

        Spacer(Modifier.height(Spacing.lg))
        AuthSwitch("New here?", "Create an account", onGoRegister)
    }
}

/** Existing accounts on this phone: one tap opens the account, no password re-entry. */
@Composable
private fun AccountPicker(
    accounts: List<com.athaura.app.data.auth.AuthUser>,
    onSwitch: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Palette.roseFaint())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "ACCOUNTS ON THIS PHONE",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.sp,
            color = Palette.roseInk(),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        accounts.forEach { account ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Open ${account.name}", onClick = { onSwitch(account.email) })
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Palette.surfaceLavender()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = account.name.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.lavenderInk()
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.ink(),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = account.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.roseInk(),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Quiet piece of context, used where a warning would be too loud. */
@Composable
private fun VoiceNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = Palette.inkMuted()
    )
}

@Composable
internal fun ForgotPasswordScreen(
    hasAccount: Boolean,
    onResetAccount: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var confirmOpen by remember { mutableStateOf(false) }
    var deleteLogs by remember { mutableStateOf(false) }

    AuthScaffold(
        eyebrow = "Account help",
        title = "There is no reset email",
        subtitle = "Accounts on Athaura are local to this phone, so there is nothing to send a link to.",
        onBack = onBack
    ) {
        InfoRow(
            icon = R.drawable.ic_lock,
            title = "Your password cannot be recovered",
            body = "Only a hash is stored. Not even the app can read the original password."
        )
        Spacer(Modifier.height(Spacing.md))
        InfoRow(
            icon = R.drawable.ic_notes,
            title = "Your cycle logs belong to the account",
            body = "They are stored on this phone under this account, so nobody who signs up later can see them."
        )
        Spacer(Modifier.height(Spacing.xl))

        if (hasAccount) {
            Text(
                text = "Starting over deletes the email, name and password on this phone. Your cycle logs stay under this account unless you choose to erase them too.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
            Spacer(Modifier.height(Spacing.md))
            SecondaryButton(
                text = "Delete account on this phone",
                onClick = { confirmOpen = true }
            )
        } else {
            Text(
                text = "There is no account on this phone yet.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }

        if (confirmOpen) {
            AlertDialog(
                onDismissRequest = { confirmOpen = false },
                title = { Text("Delete this account?") },
                text = {
                    Column {
                        Text(
                            "The email, name and password on this phone will be removed. " +
                                "You can create a new account right after."
                        )
                        Spacer(Modifier.height(Spacing.md))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deleteLogs = !deleteLogs }
                        ) {
                            Checkbox(checked = deleteLogs, onCheckedChange = { deleteLogs = it })
                            Text(
                                text = "Also delete my cycle logs",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmOpen = false
                        onResetAccount(deleteLogs)
                    }) {
                        Text(if (deleteLogs) "Delete account and logs" else "Delete account")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmOpen = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun InfoRow(icon: Int, title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Palette.surfaceLavender(), RoundedCornerShape(Radius.sm)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Palette.lavenderInk(),
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Palette.ink()
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.then(clickable(onClick = onClick))