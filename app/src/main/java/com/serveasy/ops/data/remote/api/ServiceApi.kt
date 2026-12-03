package com.serveasy.ops.data.remote.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ── DTOs ─────────────────────────────────────────────────────────────────────
// Default values prevent Gson from silently nullifying non-null Kotlin fields.

data class ServiceDto(
    val id: String = "",
    val name: String = "",
    // description may be absent
    val description: String = "",
    val price: Double = 0.0,
    val duration_minutes: Int = 0,
    val is_active: Boolean = false,
)

data class CreateServiceRequest(
    val name: String,
    val description: String,
    val price: Double,
    val duration_minutes: Int,
)

data class UpdateServiceRequest(
    val name: String,
    val description: String,
    val price: Double,
    val duration_minutes: Int,
)

data class ToggleActiveRequest(val is_active: Boolean)

// ── API ───────────────────────────────────────────────────────────────────────

interface ServiceApi {
    @GET("services")
    suspend fun getServices(
        @Query("page") page: Int = 1,
        @Query("q") query: String? = null,
    ): List<ServiceDto>

    @POST("services")
    suspend fun createService(
        @Body request: CreateServiceRequest,
    ): ServiceDto

    @PUT("services/{id}")
    suspend fun updateService(
        @Path("id") id: String,
        @Body request: UpdateServiceRequest,
    ): ServiceDto

    @PATCH("services/{id}/active")
    suspend fun toggleActive(
        @Path("id") id: String,
        @Body request: ToggleActiveRequest,
    ): ServiceDto
}
