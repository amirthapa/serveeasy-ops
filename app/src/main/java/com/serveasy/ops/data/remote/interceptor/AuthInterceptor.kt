package com.serveasy.ops.data.remote.interceptor

import com.serveasy.ops.data.security.TokenStore
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        // Capture once to avoid a race condition where another thread
        // calls clearToken() between the null-check and the usage.
        val token: String? = tokenStore.getToken()

        val request =
            if (!token.isNullOrBlank()) {
                chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }

        val response = chain.proceed(request)

        // 401 means the token is invalid or expired — sign out
        if (response.code == 401) {
            tokenStore.clearToken()
        }

        return response
    }
}
