package com.serveasy.ops.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.serveasy.ops.data.local.entity.BookingEntity
import com.serveasy.ops.data.remote.api.BookingDto
import com.serveasy.ops.data.remote.api.StatusHistoryDto
import com.serveasy.ops.domain.model.Booking
import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.domain.model.StatusHistoryEntry

// ── Safe enum parsing ─────────────────────────────────────────────────────────

/**
 * Safely converts a String to BookingStatus.
 * Returns PENDING as a safe fallback if the value is unknown —
 * avoids crashing on unexpected server values.
 */
fun String.toBookingStatusSafe(): BookingStatus =
    try {
        BookingStatus.valueOf(this.uppercase())
    } catch (e: IllegalArgumentException) {
        BookingStatus.PENDING
    }

// ── StatusHistoryDto → Domain ─────────────────────────────────────────────────

fun StatusHistoryDto.toDomain(): StatusHistoryEntry =
    StatusHistoryEntry(
        status = status.toBookingStatusSafe(),
        changedAt = changed_at,
        // already defaults to "" if absent
        changedBy = changed_by,
    )

// ── BookingDto → BookingEntity ────────────────────────────────────────────────

/**
 * Converts a network DTO to a Room entity.
 * Gson is required to serialize statusHistory as a JSON string for storage.
 * notes is nullable — stored as null in Room and displayed as empty string in UI.
 */
fun BookingDto.toEntity(gson: Gson): BookingEntity =
    BookingEntity(
        id = id.ifEmpty { error("BookingDto has empty id — cannot persist") },
        customerName = customer_name,
        customerPhone = customer_phone,
        serviceName = service_name,
        serviceSlot = service_slot,
        address = address,
        lat = lat,
        lng = lng,
        notes = notes,
        status = status.toBookingStatusSafe(),
        statusHistoryJson = gson.toJson(status_history.map { it.toDomain() }),
        lastUpdated = last_updated,
    )

// ── BookingEntity → Domain ────────────────────────────────────────────────────

/**
 * Converts a Room entity to a pure domain model.
 * Gson deserializes the status history JSON back to a list.
 * Uses TypeToken to avoid type-erasure issues with generics.
 */
fun BookingEntity.toDomain(gson: Gson): Booking {
    val historyType = object : TypeToken<List<StatusHistoryEntry>>() {}.type
    val history: List<StatusHistoryEntry> =
        try {
            gson.fromJson(statusHistoryJson, historyType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    return Booking(
        id = id,
        customerName = customerName,
        customerPhone = customerPhone,
        serviceName = serviceName,
        serviceSlot = serviceSlot,
        address = address,
        lat = lat,
        lng = lng,
        notes = notes,
        status = status,
        statusHistory = history,
        lastUpdated = lastUpdated,
    )
}
