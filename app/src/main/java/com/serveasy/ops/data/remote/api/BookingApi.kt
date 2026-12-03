package com.serveasy.ops.data.remote.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// ── DTOs ─────────────────────────────────────────────────────────────────────
// All fields have defaults so Gson never silently sets them to null at runtime,
// which would bypass Kotlin's null safety guarantees.

data class StatusHistoryDto(
    val status: String = "",
    val changed_at: String = "",
    // actor may not always be present
    val changed_by: String = "",
)

data class BookingDto(
    val id: String = "",
    val customer_name: String = "",
    // phone may be missing for some customers
    val customer_phone: String = "",
    val service_name: String = "",
    val service_slot: String = "",
    val address: String = "",
    // 0.0 means "no location yet"
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    // explicitly nullable — notes are optional
    val notes: String? = null,
    val status: String = "",
    val status_history: List<StatusHistoryDto> = emptyList(),
    val last_updated: String = "",
)

data class PaginatedBookingsResponse(
    // guard against null array in JSON
    val data: List<BookingDto> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val has_more: Boolean = false,
)

data class UpdateStatusRequest(val status: String)

data class LocationRequest(
    val lat: Double,
    val lng: Double,
    val booking_id: String,
    val recorded_at: String,
)

data class RegisterDeviceRequest(val token: String)

// ── API ───────────────────────────────────────────────────────────────────────

interface BookingApi {
    @GET("admin/bookings")
    suspend fun getBookings(
        @Query("status") status: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("q") query: String? = null,
        @Query("page") page: Int = 1,
    ): PaginatedBookingsResponse

    @GET("admin/bookings/{id}")
    suspend fun getBookingById(
        @Path("id") id: String,
    ): BookingDto

    @PATCH("admin/bookings/{id}/status")
    suspend fun updateStatus(
        @Path("id") id: String,
        @Body request: UpdateStatusRequest,
    ): BookingDto

    @POST("staff/location")
    suspend fun postLocation(
        @Body request: LocationRequest,
    )

    @POST("devices")
    suspend fun registerFcmToken(
        @Body request: RegisterDeviceRequest,
    )
}
