package com.athaura.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.auth.AuthResult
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
    val hasAccount: Boolean = false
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
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(hasAccount = LocalAuthRepository.hasAccount())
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

    fun resetLocalAccount() {
        viewModelScope.launch {
            LocalAuthRepository.resetLocalAccount()
            _uiState.value = AuthUiState(
                mode = AuthMode.Register,
                hasAccount = false
            )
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