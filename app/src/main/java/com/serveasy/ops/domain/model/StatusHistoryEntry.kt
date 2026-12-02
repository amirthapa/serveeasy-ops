package com.serveasy.ops.domain.model

data class StatusHistoryEntry(
    val status: BookingStatus,
    val changedAt: String,
    val changedBy: String
)
