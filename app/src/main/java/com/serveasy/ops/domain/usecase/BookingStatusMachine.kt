package com.serveasy.ops.domain.usecase

import com.serveasy.ops.domain.model.BookingStatus

object BookingStatusMachine {
    private val transitions: Map<BookingStatus, List<BookingStatus>> =
        mapOf(
            BookingStatus.PENDING to listOf(BookingStatus.CONFIRMED, BookingStatus.CANCELLED),
            BookingStatus.CONFIRMED to listOf(BookingStatus.IN_PROGRESS, BookingStatus.CANCELLED),
            BookingStatus.IN_PROGRESS to listOf(BookingStatus.COMPLETED),
            BookingStatus.COMPLETED to emptyList(),
            BookingStatus.CANCELLED to emptyList(),
        )

    fun allowedTransitions(current: BookingStatus): List<BookingStatus> = transitions[current] ?: emptyList()

    fun canTransition(
        from: BookingStatus,
        to: BookingStatus,
    ): Boolean = transitions[from]?.contains(to) == true

    fun label(status: BookingStatus): String =
        when (status) {
            BookingStatus.PENDING -> "Pending"
            BookingStatus.CONFIRMED -> "Confirmed"
            BookingStatus.IN_PROGRESS -> "In Progress"
            BookingStatus.COMPLETED -> "Completed"
            BookingStatus.CANCELLED -> "Cancelled"
        }
}
