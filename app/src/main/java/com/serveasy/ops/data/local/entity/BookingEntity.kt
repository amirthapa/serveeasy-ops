package com.serveasy.ops.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.serveasy.ops.domain.model.BookingStatus

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val customerPhone: String,
    val serviceName: String,
    val serviceSlot: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val notes: String,
    val status: BookingStatus,
    val statusHistoryJson: String, // JSON-encoded list of StatusHistoryEntry
    val lastUpdated: String
)
