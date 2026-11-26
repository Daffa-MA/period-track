package com.athaura.app.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.athaura.app.R
import com.athaura.app.core.animation.Motion
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.data.cloud.GoogleSignIn
import com.athaura.app.core.components.SecondaryButton
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing

/**
 * Signed-out surface. Auth is its own small graph with no bottom navigation, so a
 * half-signed-in user can never wander into the tracker.
 */
@Composable
fun AuthFlow(viewModel: AuthViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    // Read once here: the sign-in call needs an Activity context, not the merged `when` scope.
    val activityContext = LocalContext.current
    val googleAvailable = GoogleSignIn.isAvailable(activityContext)

    LaunchedEffect(Unit) { viewModel.clearForm() }

    // Without this, system back on Register/Login drops the user out of the app entirely.
    BackHandler(enabled = uiState.mode != AuthMode.Welcome) {
        viewModel.goTo(
            if (uiState.mode == AuthMode.ForgotPassword) AuthMode.Login else AuthMode.Welcome
        )
    }

    AnimatedContent(
        targetState = uiState.mode,
        transitionSpec = {
            val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
            (fadeIn(tween(Motion.DetailMs)) + slideInHorizontally(tween(Motion.DetailMs)) { it / 12 * dir })
                .togetherWith(
                    fadeOut(tween(Motion.TabMs)) + slideOutHorizontally(tween(Motion.DetailMs)) { -it / 12 * dir }
                )
        },
        label = "authFlow"
    ) { mode ->
        when (mode) {
            AuthMode.Welcome -> WelcomeScreen(
                hasAccount = uiState.hasAccount,
                onRegister = { viewModel.goTo(AuthMode.Register) },
                onLogin = { viewModel.goTo(AuthMode.Login) },
                onForgot = { viewModel.goTo(AuthMode.ForgotPassword) }
            )

            AuthMode.Register -> RegisterScreen(
                uiState = uiState,
                onName = viewModel::onName,
                onEmail = viewModel::onEmail,
                onPassword = viewModel::onPassword,
                onConfirm = viewModel::onConfirm,
                onTogglePassword = viewModel::togglePasswordVisible,
                onSubmit = viewModel::submit,
                onBack = { viewModel.goTo(AuthMode.Welcome) },
                onGoLogin = { viewModel.goTo(AuthMode.Login) }
            )

            AuthMode.Login -> LoginScreen(
                uiState = uiState,
                onEmail = viewModel::onEmail,
                onPassword = viewModel::onPassword,
                onTogglePassword = viewModel::togglePasswordVisible,
                onSubmit = viewModel::submit,
                onBack = { viewModel.goTo(AuthMode.Welcome) },
                onGoRegister = { viewModel.goTo(AuthMode.Register) },
                onForgot = { viewModel.goTo(AuthMode.ForgotPassword) },
                onSwitchAccount = viewModel::switchAccount,
                googleAvailable = googleAvailable,
                onGoogleSignIn = { viewModel.signInWithGoogle(activityContext) }
            )

            AuthMode.ForgotPassword -> ForgotPasswordScreen(
                hasAccount = uiState.hasAccount,
                onResetAccount = viewModel::resetLocalAccount,
                onBack = { viewModel.goTo(AuthMode.Login) }
            )
        }
    }
}

@Composable
internal fun AuthScaffold(
    eyebrow: String,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = Spacing.xl)
    ) {
        Spacer(Modifier.height(Spacing.md))
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_arrow_right),
                    contentDescription = "Back",
                    tint = Palette.ink(),
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(180f)
                )
            }
        } else {
            Spacer(Modifier.height(40.dp))
        }
        Spacer(Modifier.height(Spacing.lg))
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Palette.inkSoft(),
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Palette.ink()
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.inkMuted()
        )
        Spacer(Modifier.height(Spacing.xl))
        content()
        Spacer(Modifier.height(Spacing.xxl))
    }
}

@Composable
internal fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Palette.inkMuted(),
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(Spacing.sm))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                if (placeholder.isNotEmpty()) {
                    Text(placeholder, color = Palette.inkMuted())
                }
            },
            isError = error != null,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(Radius.md),
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction,
                capitalization = capitalization
            ),
            trailingIcon = {
                if (isPassword && onTogglePassword != null) {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            painter = painterResource(
                                if (passwordVisible) R.drawable.ic_eye_closed else R.drawable.ic_eye
                            ),
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = Palette.inkMuted(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Palette.roseInk(),
                // Solid, >= 3:1 against cream so the field edge is a real boundary, not a hint.
                unfocusedBorderColor = Palette.fieldBorder(),
                errorBorderColor = Palette.roseInk(),
                cursorColor = Palette.roseInk(),
                focusedTextColor = Palette.ink(),
                unfocusedTextColor = Palette.ink()
            )
        )
        if (error != null) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.roseInk()
            )
        }
        Spacer(Modifier.height(Spacing.md))
    }
}

@Composable
internal fun AuthErrorBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.md)
            .background(Palette.roseFaint(), RoundedCornerShape(Radius.md))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = Palette.roseInk()
        )
    }
}

@Composable
internal fun AuthSubmitButton(
    label: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        PrimaryButton(
            text = if (loading) " " else label,
            onClick = onClick,
            enabled = enabled && !loading
        )
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(20.dp),
                strokeWidth = 2.dp,
                color = Palette.onRoseSolid()
            )
        }
    }
}

/** Thin rule with a word in the middle, so the two sign-in paths read as alternatives. */
@Composable
internal fun AuthOrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = Palette.cardBorder())
        Text(
            text = "or",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.inkMuted()
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = Palette.cardBorder())
    }
}

/**
 * Google sign-in. The mark is drawn from the four brand colours instead of shipping a logo
 * asset, and the label says what it does: this is the cloud identity, not a local unlock.
 */
@Composable
internal fun AuthGoogleButton(loading: Boolean, onClick: () -> Unit) {
    SecondaryButton(
        text = if (loading) "Signing in…" else "Continue with Google",
        onClick = onClick,
        enabled = !loading,
        leading = { GoogleMark() }
    )
}

/** Four brand-coloured squares: drawn, not a bundled logo asset. */
@Composable
private fun GoogleMark() {
    Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
        val colours = listOf(
            Color(0xFF4285F4),
            Color(0xFFEA4335),
            Color(0xFFFBBC05),
            Color(0xFF34A853)
        )
        colours.forEach { tint ->
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(tint)
            )
        }
    }
}

@Composable
internal fun AuthSwitch(question: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(question, style = MaterialTheme.typography.bodyMedium, color = Palette.inkMuted())
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = action,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.roseInk(),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onClick)
        )
    }
}

@Composable
internal fun PrivacyNote(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = Palette.inkSoft(),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp)
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = Palette.inkMuted())
    }
}
