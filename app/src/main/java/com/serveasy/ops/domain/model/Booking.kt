package com.serveasy.ops.domain.model

data class Booking(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val serviceName: String,
    val serviceSlot: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val notes: String,
    val status: BookingStatus,
    val statusHistory: List<StatusHistoryEntry>,
    val lastUpdated: String
)
