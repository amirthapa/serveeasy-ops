package com.serveasy.ops.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import com.serveasy.ops.data.repository.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.collectLatest

@HiltViewModel
class MapViewModel
    @Inject
    constructor(
        private val bookingRepository: BookingRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(MapUiState())
        val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

        init {
            observeBookings()
            viewModelScope.launch { bookingRepository.syncFromNetwork() }
            runCatching { Firebase.analytics.logEvent("map_opened", null) }
        }

        fun onPermissionResult(granted: Boolean) {
            _uiState.update { it.copy(permissionGranted = granted) }
        }

        fun onPermissionPermanentlyDenied() {
            _uiState.update { it.copy(permissionGranted = false, permissionPermanentlyDenied = true) }
        }

        fun onLocationUpdate(latLng: LatLng) {
            _uiState.update { it.copy(userLocation = latLng) }
        }

        private fun observeBookings() {
            viewModelScope.launch {
                bookingRepository.observeBookings().collectLatest { bookings ->
                    val mapBookings = bookings.filter { it.lat != 0.0 && it.lng != 0.0 }
                    _uiState.update { it.copy(todayBookings = mapBookings) }
                }
            }
        }
    }
