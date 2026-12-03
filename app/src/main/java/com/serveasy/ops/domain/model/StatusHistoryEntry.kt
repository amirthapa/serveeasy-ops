package com.serveasy.ops.domain.model

data class StatusHistoryEntry(
    val status: BookingStatus,
    val changedAt: String,
    // actor may be absent for system-generated transitions
    val changedBy: String = "",
)
