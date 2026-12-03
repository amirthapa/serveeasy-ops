package com.serveasy.ops.data.remote.api

import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequest(
    val email: String,
    val password: String,
)

// Default values guard against Gson bypassing Kotlin null safety at runtime.
// If a field is absent in JSON, Gson sets it to null — crashing when used.
// Defaults make missing-field behaviour explicit and safe.
data class UserDto(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "",
)

data class LoginResponse(
    val access_token: String = "",
    val expires_in: Int = 0,
    // nullable — login might fail without a user object
    val user: UserDto? = null,
)

interface AuthApi {
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest,
    ): LoginResponse
}
