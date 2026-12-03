package com.serveasy.ops.ui.map

import com.google.android.gms.maps.model.LatLng
import com.serveasy.ops.domain.model.Booking

data class MapUiState(
    val todayBookings: List<Booking> = emptyList(),
    val userLocation: LatLng? = null,
    val permissionGranted: Boolean = false,
    // true when user tapped "Don't ask again" — UI must direct to Settings instead of re-requesting
    val permissionPermanentlyDenied: Boolean = false,
)
