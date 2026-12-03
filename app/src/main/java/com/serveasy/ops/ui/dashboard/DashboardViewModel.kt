package com.serveasy.ops.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serveasy.ops.data.repository.AuthRepository
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.data.security.TokenStore
import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.domain.model.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel
    @Inject
    constructor(
        private val bookingRepository: BookingRepository,
        private val authRepository: AuthRepository,
        private val tokenStore: TokenStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DashboardUiState())
        val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

        init {
            loadRole()
            observeCounts()
            refresh()
        }

        private fun loadRole() {
            val role = when (tokenStore.getRole()) {
                "ADMIN" -> UserRole.ADMIN
                "STAFF" -> UserRole.STAFF
                else -> null
            }
            _uiState.update { it.copy(userRole = role) }
        }

        fun logout() {
            authRepository.logout()
            _uiState.update { it.copy(isLoggedOut = true) }
        }

        private fun observeCounts() {
            viewModelScope.launch {
                combine(
                    bookingRepository.observeCountByStatus(BookingStatus.PENDING),
                    bookingRepository.observeCountByStatus(BookingStatus.CONFIRMED),
                    bookingRepository.observeCountByStatus(BookingStatus.IN_PROGRESS),
                ) { pending, confirmed, inProgress ->
                    Triple(pending, confirmed, inProgress)
                }.collect { (pending, confirmed, inProgress) ->
                    _uiState.update {
                        it.copy(
                            pendingCount = pending,
                            confirmedCount = confirmed,
                            inProgressCount = inProgress,
                        )
                    }
                }
            }
        }

        fun refresh() {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, error = null) }
                bookingRepository.syncFromNetwork().fold(
                    onSuccess = {
                        _uiState.update {
                            it.copy(isRefreshing = false, lastSyncedAt = System.currentTimeMillis())
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(isRefreshing = false, error = error.message)
                        }
                    },
                )
            }
        }

        fun clearError() {
            _uiState.update { it.copy(error = null) }
        }

        fun clearLoggedOut() {
            _uiState.update { it.copy(isLoggedOut = false) }
        }
    }
