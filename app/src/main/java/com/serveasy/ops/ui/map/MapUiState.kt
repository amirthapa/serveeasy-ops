package com.serveasy.ops.ui.map

import com.google.android.gms.maps.model.LatLng
import com.serveasy.ops.domain.model.Booking

data class MapUiState(
    val todayBookings: List<Booking> = emptyList(),
    val userLocation: LatLng? = null,
    val permissionGranted: Boolean = false
)
