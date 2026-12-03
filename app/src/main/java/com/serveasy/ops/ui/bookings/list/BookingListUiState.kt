package com.serveasy.ops.ui.bookings.list

import com.serveasy.ops.domain.model.Booking
import com.serveasy.ops.domain.model.BookingStatus

data class BookingListUiState(
    val bookings: List<Booking> = emptyList(),
    // null = All
    val selectedStatus: BookingStatus? = null,
    val searchQuery: String = "",
    // null = no date bound; "yyyy-MM-dd" string when set
    val fromDate: String? = null,
    val toDate: String? = null,
    val isLoading: Boolean = false,
    val currentPage: Int = 1,
    val hasMore: Boolean = false,
)
