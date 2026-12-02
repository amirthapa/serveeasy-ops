package com.serveasy.ops.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.domain.model.BookingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val bookingRepository: BookingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observeCounts()
        refresh()
    }

    private fun observeCounts() {
        viewModelScope.launch {
            combine(
                bookingRepository.observeCountByStatus(BookingStatus.PENDING),
                bookingRepository.observeCountByStatus(BookingStatus.CONFIRMED),
                bookingRepository.observeCountByStatus(BookingStatus.IN_PROGRESS)
            ) { pending, confirmed, inProgress ->
                Triple(pending, confirmed, inProgress)
            }.collect { (pending, confirmed, inProgress) ->
                _uiState.update {
                    it.copy(
                        pendingCount = pending,
                        confirmedCount = confirmed,
                        inProgressCount = inProgress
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
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
