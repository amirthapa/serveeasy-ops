package com.serveasy.ops.domain.model

data class Booking(
    val id: String,
    val customerName: String,
    val customerPhone: String = "",             // phone may not always be provided
    val serviceName: String,
    val serviceSlot: String,
    val address: String,
    val lat: Double = 0.0,                      // 0.0 means no location attached yet
    val lng: Double = 0.0,
    val notes: String? = null,                  // explicitly nullable — optional field
    val status: BookingStatus,
    val statusHistory: List<StatusHistoryEntry> = emptyList(),
    val lastUpdated: String
)
