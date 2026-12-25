package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.CompanySettings
import com.example.data.security.PinSecurity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PinErrorType {
    NONE,
    WRONG_PIN,
    MISMATCH,
    INVALID_FORMAT,
    WRONG_CURRENT_PIN
}

data class AuthUiState(
    val isLoading: Boolean = true,
    val isPinConfigured: Boolean = false,
    val isAuthenticated: Boolean = false,
    val pinInput: String = "",
    val confirmPinInput: String = "",
    val isConfirmStep: Boolean = false,
    val errorType: PinErrorType = PinErrorType.NONE,
    val failedAttempts: Int = 0
)

class AuthViewModel(private val preferences: AppPreferences) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val companySettings: StateFlow<CompanySettings> = preferences.companySettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CompanySettings()
        )

    init {
        viewModelScope.launch {
            val hasPin = preferences.hasPin()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isPinConfigured = hasPin,
                    isAuthenticated = false
                )
            }
        }
    }

    fun onDigitEntered(digit: String) {
        val state = _uiState.value
        if (digit.length != 1 || digit[0] !in '0'..'9') return
        _uiState.update { it.copy(errorType = PinErrorType.NONE) }

        if (!state.isPinConfigured && state.isConfirmStep) {
            if (state.confirmPinInput.length < 4) {
                val updated = state.confirmPinInput + digit
                _uiState.update { it.copy(confirmPinInput = updated) }
                if (updated.length == 4) {
                    finalizePinSetup(state.pinInput, updated)
                }
            }
        } else {
            if (state.pinInput.length < 4) {
                val updated = state.pinInput + digit
                _uiState.update { it.copy(pinInput = updated) }
                if (updated.length == 4) {
                    if (!state.isPinConfigured) {
                        _uiState.update { it.copy(isConfirmStep = true, errorType = PinErrorType.NONE) }
                    } else {
                        attemptLogin(updated)
                    }
                }
            }
        }
    }

    fun onBackspace() {
        val state = _uiState.value
        if (!state.isPinConfigured && state.isConfirmStep) {
            if (state.confirmPinInput.isNotEmpty()) {
                _uiState.update {
                    it.copy(confirmPinInput = it.confirmPinInput.dropLast(1), errorType = PinErrorType.NONE)
                }
            } else {
                _uiState.update { it.copy(isConfirmStep = false, errorType = PinErrorType.NONE) }
            }
        } else {
            _uiState.update {
                it.copy(pinInput = it.pinInput.dropLast(1), errorType = PinErrorType.NONE)
            }
        }
    }

    fun onClear() {
        _uiState.update { state ->
            if (!state.isPinConfigured && state.isConfirmStep) {
                state.copy(confirmPinInput = "", errorType = PinErrorType.NONE)
            } else {
                state.copy(pinInput = "", errorType = PinErrorType.NONE)
            }
        }
    }

    fun restartSetup() {
        _uiState.update {
            it.copy(pinInput = "", confirmPinInput = "", isConfirmStep = false, errorType = PinErrorType.NONE)
        }
    }

    private fun finalizePinSetup(newPin: String, confirmPin: String) {
        if (!PinSecurity.isValidPinFormat(newPin)) {
            _uiState.update {
                it.copy(pinInput = "", confirmPinInput = "", isConfirmStep = false, errorType = PinErrorType.INVALID_FORMAT)
            }
            return
        }
        if (newPin != confirmPin) {
            _uiState.update {
                it.copy(confirmPinInput = "", errorType = PinErrorType.MISMATCH)
            }
            return
        }
        viewModelScope.launch {
            preferences.saveNewPin(newPin)
            _uiState.update {
                it.copy(
                    isPinConfigured = true,
                    isAuthenticated = true,
                    pinInput = "",
                    confirmPinInput = "",
                    isConfirmStep = false,
                    errorType = PinErrorType.NONE
                )
            }
        }
    }

    private fun attemptLogin(pin: String) {
        viewModelScope.launch {
            val valid = preferences.verifyPin(pin)
            if (valid) {
                _uiState.update {
                    it.copy(
                        isAuthenticated = true,
                        pinInput = "",
                        errorType = PinErrorType.NONE,
                        failedAttempts = 0
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        pinInput = "",
                        errorType = PinErrorType.WRONG_PIN,
                        failedAttempts = it.failedAttempts + 1
                    )
                }
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                pinInput = "",
                confirmPinInput = "",
                isConfirmStep = false,
                errorType = PinErrorType.NONE
            )
        }
    }

    companion object {
        fun factory(preferences: AppPreferences) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AuthViewModel(preferences) as T
        }
    }
}
