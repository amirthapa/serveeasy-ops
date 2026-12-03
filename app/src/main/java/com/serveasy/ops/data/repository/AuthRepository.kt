package com.serveasy.ops.data.repository

import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.serveasy.ops.BuildConfig
import com.serveasy.ops.data.remote.api.AuthApi
import com.serveasy.ops.data.remote.api.LoginRequest
import com.serveasy.ops.data.remote.websocket.BookingWebSocketManager
import com.serveasy.ops.data.security.TokenStore
import com.serveasy.ops.domain.model.User
import com.serveasy.ops.domain.model.UserRole
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository
    @Inject
    constructor(
        private val authApi: AuthApi,
        private val tokenStore: TokenStore,
        private val bookingWebSocketManager: BookingWebSocketManager,
    ) {
        /**
         * Authenticates the user against the API.
         *
         * Flow:
         * 1. POST /auth/login with email + password
         * 2. Validate the returned role — only ADMIN and STAFF can sign in
         * 3. Save the JWT to EncryptedSharedPreferences via TokenStore
         * 4. Return the domain User model
         *
         * Returns Result.failure for:
         * • 401 wrong credentials
         * • 403 insufficient role (customer account attempting login)
         * • Missing/null user object in response
         * • Unknown role string from server
         * • Network errors (IOException)
         */
        suspend fun login(
            email: String,
            password: String,
        ): Result<User> =
            try {
                val response = authApi.login(LoginRequest(email.trim(), password))

                // Guard: response must carry a user object
                val userDto =
                    response.user
                        ?: return Result.failure(Exception("Server returned no user data"))

                // Guard: access_token must not be blank
                if (response.access_token.isBlank()) {
                    return Result.failure(Exception("Server returned an empty token"))
                }

                // Guard: only ADMIN and STAFF roles are allowed to sign in
                val role =
                    when (userDto.role.uppercase()) {
                        "ADMIN" -> UserRole.ADMIN
                        "STAFF" -> UserRole.STAFF
                        else -> return Result.failure(
                            Exception("Access denied: role '${userDto.role}' is not permitted"),
                        )
                    }

                // Persist token and role securely — survives process death and app restart
                tokenStore.saveToken(response.access_token)
                tokenStore.saveRole(role.name)

                bookingWebSocketManager.connect(BuildConfig.WS_URL)

                Result.success(
                    User(
                        id = userDto.id,
                        name = userDto.name,
                        email = userDto.email,
                        role = role,
                    ),
                )
            } catch (e: HttpException) {
                when (e.code()) {
                    401 -> Result.failure(Exception("Invalid email or password"))
                    403 -> Result.failure(Exception("Your account does not have access to this app"))
                    else -> {
                        runCatching { Firebase.crashlytics.recordException(e) }
                        Result.failure(Exception("Login failed: server error ${e.code()}"))
                    }
                }
            } catch (e: IOException) {
                runCatching { Firebase.crashlytics.recordException(e) }
                Result.failure(Exception("No network connection. Please check your internet and try again."))
            }

        /**
         * Signs the user out locally:
         * • Clears the encrypted token
         * • Disconnects the WebSocket (Block 14)
         *
         * Does NOT call a server logout endpoint (stateless JWT — token simply expires).
         */
        fun logout() {
            tokenStore.clearToken()
            tokenStore.clearRole()
            bookingWebSocketManager.disconnect()
        }

        fun isLoggedIn(): Boolean = tokenStore.hasToken()
    }
