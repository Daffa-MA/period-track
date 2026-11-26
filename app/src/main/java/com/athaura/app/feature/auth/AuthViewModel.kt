package com.athaura.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.auth.AuthResult
import com.athaura.app.data.auth.AuthUser
import com.athaura.app.data.auth.LocalAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class AuthMode { Welcome, Register, Login, ForgotPassword }

enum class AuthField { Name, Email, Password, Confirm }

data class AuthUiState(
    val mode: AuthMode = AuthMode.Welcome,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val passwordVisible: Boolean = false,
    val fieldErrors: Map<AuthField, String> = emptyMap(),
    val error: String? = null,
    val isLoading: Boolean = false,
    val hasAccount: Boolean = false,
    /** Accounts already on this phone, newest last. Empty on a first run. */
    val accounts: List<AuthUser> = emptyList()
) {
    /**
     * Kept enabled even on an empty form: a disabled button with no message is a dead end.
     * Tapping it surfaces the field errors instead.
     */
    val canSubmit: Boolean
        get() = !isLoading
}

class AuthViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    init {
        // Track the session continuously: this ViewModel survives logout, and a stale
        // hasAccount=false made the welcome screen offer "Create account" while an account
        // existed, so every sign-up was rejected afterwards.
        viewModelScope.launch {
            LocalAuthRepository.session.collect {
                refreshLists()
            }
        }
        viewModelScope.launch { refreshLists() }
    }

    /**
     * Google sign-in. Firebase authenticates first; only then do we create or open the matching
     * profile on this phone, so a cancelled dialog leaves the app exactly as it was.
     */
    fun signInWithGoogle(context: android.content.Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val failure = com.athaura.app.data.cloud.GoogleSignIn.signIn(context)
            if (failure != null) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = failure)
                return@launch
            }
            val firebaseUser = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }.getOrNull()
            val email = firebaseUser?.email
            if (email.isNullOrBlank()) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Google did not return an email address.")
                return@launch
            }
            val name = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore('@')
            when (val result = LocalAuthRepository.signInWithGoogle(email, name)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = null)
                    clearForm()
                    // Google is only here for the cloud copy, so signing in backs the phone up
                    // (or brings the cloud down on a fresh phone) without another tap.
                    runCatching {
                        com.athaura.app.data.cloud.CloudSync.firstSyncAfterSignIn(context)
                    }
                }
                is AuthResult.Failure -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun goTo(mode: AuthMode) {
        // Never carry a typed password across screens: it does not belong to the new form.
        _uiState.value = _uiState.value.copy(
            mode = mode,
            password = "",
            confirm = "",
            error = null,
            fieldErrors = emptyMap()
        )
    }

    fun onName(value: String) = update { copy(name = value) }
    fun onEmail(value: String) = update { copy(email = value) }
    fun onPassword(value: String) = update { copy(password = value) }
    fun onConfirm(value: String) = update { copy(confirm = value) }
    fun togglePasswordVisible() = update { copy(passwordVisible = !passwordVisible) }
    fun clearError() = update { copy(error = null) }

    /**
     * The ViewModel is activity-scoped, so it outlives the signed-in session. Without this,
     * the next person to open the form sees the previous user's name and email.
     */
    fun clearForm() {
        // Keep the account list: it is device state, not something the previous person typed.
        _uiState.value = AuthUiState(
            mode = _uiState.value.mode,
            hasAccount = _uiState.value.hasAccount,
            accounts = _uiState.value.accounts
        )
        viewModelScope.launch { refreshLists() }
    }

    /** Re-reads the on-disk accounts after any change so every screen tells the truth. */
    fun refreshAccountState() {
        viewModelScope.launch { refreshLists() }
    }

    /** Opens another account that lives on this phone and reloads the app around it. */
    fun switchAccount(email: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            when (val result = LocalAuthRepository.switchTo(email)) {
                is AuthResult.Success -> _uiState.value = _uiState.value.copy(isLoading = false)
                is AuthResult.Failure -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = result.message
                )
            }
        }
    }

    private suspend fun refreshLists() {
        val exists = LocalAuthRepository.hasAccount()
        val list = LocalAuthRepository.accounts()
        _uiState.value = _uiState.value.copy(hasAccount = exists, accounts = list)
    }

    private fun update(block: AuthUiState.() -> AuthUiState) {
        val next = _uiState.value.block()
        // Re-validate live once a field has been touched, but do not nag on a fresh form.
        val errors = when (next.mode) {
            AuthMode.Register -> validateRegister(next, onlyTouched = true)
            AuthMode.Login -> validateLogin(next, onlyTouched = true)
            else -> emptyMap()
        }
        _uiState.value = next.copy(fieldErrors = errors, error = null)
    }

    fun submit() {
        val state = _uiState.value
        val errors = when (state.mode) {
            AuthMode.Register -> validateRegister(state, onlyTouched = false)
            AuthMode.Login -> validateLogin(state, onlyTouched = false)
            else -> emptyMap()
        }
        if (errors.isNotEmpty()) {
            _uiState.value = state.copy(fieldErrors = errors, error = null)
            return
        }

        _uiState.value = state.copy(isLoading = true, error = null, fieldErrors = emptyMap())
        viewModelScope.launch {
            val result = when (state.mode) {
                AuthMode.Register -> LocalAuthRepository.register(
                    name = state.name,
                    email = state.email,
                    password = state.password
                )
                AuthMode.Login -> LocalAuthRepository.login(
                    email = state.email,
                    password = state.password
                )
                else -> AuthResult.Failure("Nothing to submit.")
            }
            _uiState.value = when (result) {
                is AuthResult.Success -> _uiState.value.copy(isLoading = false)
                is AuthResult.Failure -> _uiState.value.copy(isLoading = false, error = result.message)
            }
        }
    }

    fun resetLocalAccount(deleteLogs: Boolean) {
        viewModelScope.launch {
            val deleted = LocalAuthRepository.resetLocalAccount(deleteLogs)
            _uiState.value = if (deleted) {
                AuthUiState(mode = AuthMode.Welcome, hasAccount = false)
            } else {
                _uiState.value.copy(
                    error = "Could not delete the account on this phone. Try again."
                )
            }
        }
    }

    private fun validateRegister(state: AuthUiState, onlyTouched: Boolean): Map<AuthField, String> {
        val errors = mutableMapOf<AuthField, String>()
        if (!onlyTouched || state.name.isNotBlank()) {
            if (state.name.trim().length < 2) {
                errors[AuthField.Name] = "Use at least 2 characters."
            }
        }
        if (!onlyTouched || state.email.isNotBlank()) {
            if (!EMAIL.matches(state.email.trim())) {
                errors[AuthField.Email] = "That email does not look right."
            }
        }
        if (!onlyTouched || state.password.isNotBlank()) {
            when {
                state.password.length < 8 -> errors[AuthField.Password] = "At least 8 characters."
                !state.password.any(Char::isLetter) || !state.password.any(Char::isDigit) ->
                    errors[AuthField.Password] = "Mix letters and numbers."
            }
        }
        if (!onlyTouched || state.confirm.isNotBlank()) {
            if (state.confirm != state.password) {
                errors[AuthField.Confirm] = "Passwords do not match."
            }
        }
        return errors
    }

    private fun validateLogin(state: AuthUiState, onlyTouched: Boolean): Map<AuthField, String> {
        val errors = mutableMapOf<AuthField, String>()
        if (!onlyTouched || state.email.isNotBlank()) {
            if (state.email.isBlank()) errors[AuthField.Email] = "Enter your email."
        }
        if (!onlyTouched || state.password.isNotBlank()) {
            if (state.password.isBlank()) errors[AuthField.Password] = "Enter your password."
        }
        return errors
    }

    private companion object {
        val EMAIL = Regex("^[\\w.+-]+@[\\w-]+\\.[\\w.-]{2,}$")
    }
}