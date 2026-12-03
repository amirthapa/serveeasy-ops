package com.serveasy.ops.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serveasy.ops.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel
    @Inject
    constructor(
        private val authRepository: AuthRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(LoginUiState())
        val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

        fun onEmailChange(email: String) {
            _uiState.update { it.copy(email = email, errorMessage = null) }
        }

        fun onPasswordChange(password: String) {
            _uiState.update { it.copy(password = password, errorMessage = null) }
        }

        fun login() {
            if (!validate()) return

            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }

                val result =
                    authRepository.login(
                        email = _uiState.value.email.trim(),
                        password = _uiState.value.password,
                    )

                result.fold(
                    onSuccess = {
                        _uiState.update { it.copy(isLoading = false, isLoginSuccess = true) }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = error.message)
                        }
                    },
                )
            }
        }

        private fun validate(): Boolean {
            val state = _uiState.value

            if (state.email.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Email is required") }
                return false
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches()) {
                _uiState.update { it.copy(errorMessage = "Enter a valid email address") }
                return false
            }

            if (state.password.length < 6) {
                _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters") }
                return false
            }

            return true
        }
    }
