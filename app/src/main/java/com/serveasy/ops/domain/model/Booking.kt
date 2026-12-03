package com.serveasy.ops.domain.model

data class Booking(
    val id: String,
    val customerName: String,
    // phone may not always be provided
    val customerPhone: String = "",
    val serviceName: String,
    val serviceSlot: String,
    val address: String,
    // 0.0 means no location attached yet
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    // explicitly nullable — optional field
    val notes: String? = null,
    val status: BookingStatus,
    val statusHistory: List<StatusHistoryEntry> = emptyList(),
    val lastUpdated: String,
)
