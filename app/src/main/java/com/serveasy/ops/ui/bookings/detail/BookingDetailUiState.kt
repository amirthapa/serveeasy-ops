package com.serveasy.ops.ui.bookings.detail

import com.serveasy.ops.domain.model.Booking
import com.serveasy.ops.domain.model.BookingStatus

data class BookingDetailUiState(
    val booking: Booking? = null,
    val allowedActions: List<BookingStatus> = emptyList(),
    val isUpdating: Boolean = false,
    val error: String? = null,
    val conflictMessage: String? = null,
)
