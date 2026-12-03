package com.serveasy.ops.ui.bookings.detail

import android.content.Context
import android.content.Intent
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.analytics.ktx.logEvent
import com.google.firebase.ktx.Firebase
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.data.repository.ConflictException
import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.domain.usecase.BookingStatusMachine
import com.serveasy.ops.service.LocationForegroundService
import com.serveasy.ops.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookingDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val bookingRepository: BookingRepository,
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        private val bookingId: String = checkNotNull(savedStateHandle[Routes.ARG_BOOKING_ID])

        private val _uiState = MutableStateFlow(BookingDetailUiState())
        val uiState: StateFlow<BookingDetailUiState> = _uiState.asStateFlow()

        init {
            observeBooking()
        }

        private fun observeBooking() {
            viewModelScope.launch {
                bookingRepository.observeBookingById(bookingId).collect { booking ->
                    _uiState.update { state ->
                        state.copy(
                            booking = booking,
                            allowedActions =
                                booking?.let {
                                    BookingStatusMachine.allowedTransitions(it.status)
                                } ?: emptyList(),
                        )
                    }
                }
            }
        }

        fun updateStatus(newStatus: BookingStatus) {
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdating = true, error = null) }

                bookingRepository.updateStatus(bookingId, newStatus).fold(
                    onSuccess = {
                        _uiState.update { it.copy(isUpdating = false) }
                        handleServiceLifecycle(newStatus)
                        runCatching {
                            Firebase.analytics.logEvent("booking_status_changed") {
                                param("booking_id", bookingId)
                                param("new_status", newStatus.name)
                            }
                        }
                    },
                    onFailure = { error ->
                        if (error is ConflictException) {
                            _uiState.update {
                                it.copy(isUpdating = false, conflictMessage = error.message)
                            }
                        } else {
                            _uiState.update {
                                it.copy(isUpdating = false, error = error.message)
                            }
                        }
                    },
                )
            }
        }

        fun clearConflict() {
            _uiState.update { it.copy(conflictMessage = null) }
        }

        fun clearError() {
            _uiState.update { it.copy(error = null) }
        }

        private fun handleServiceLifecycle(newStatus: BookingStatus) {
            when (newStatus) {
                BookingStatus.IN_PROGRESS -> {
                    val intent =
                        Intent(context, LocationForegroundService::class.java)
                            .putExtra(LocationForegroundService.EXTRA_BOOKING_ID, bookingId)
                    context.startForegroundService(intent)
                }
                BookingStatus.COMPLETED,
                BookingStatus.CANCELLED,
                -> {
                    context.stopService(Intent(context, LocationForegroundService::class.java))
                }
                else -> Unit
            }
        }
    }
