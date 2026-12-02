package com.serveasy.ops.ui.bookings.list

import com.serveasy.ops.domain.model.Booking
import com.serveasy.ops.domain.model.BookingStatus

data class BookingListUiState(
    val bookings: List<Booking> = emptyList(),
    val selectedStatus: BookingStatus? = null, // null = All
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val currentPage: Int = 1,
    val hasMore: Boolean = false
)
