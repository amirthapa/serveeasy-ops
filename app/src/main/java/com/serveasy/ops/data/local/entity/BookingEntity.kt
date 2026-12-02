package com.serveasy.ops.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.serveasy.ops.domain.model.BookingStatus

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val customerPhone: String = "",
    val serviceName: String,
    val serviceSlot: String,
    val address: String,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val notes: String? = null,          // nullable to match domain model and DTO
    val status: BookingStatus,
    val statusHistoryJson: String = "[]",   // JSON array — default to empty array
    val lastUpdated: String
)
