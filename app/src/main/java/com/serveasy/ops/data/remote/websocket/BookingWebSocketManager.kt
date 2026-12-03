package com.serveasy.ops.data.remote.websocket

import android.util.Log
import com.google.gson.Gson
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.remote.api.BookingDto
import com.serveasy.ops.data.repository.toEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingWebSocketManager
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
        private val bookingDao: BookingDao,
        private val gson: Gson,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile private var webSocket: WebSocket? = null

        @Volatile private var activeWsUrl: String? = null

        @Volatile private var retryDelayMs = INITIAL_RETRY_DELAY_MS

        // ── Public API ────────────────────────────────────────────────────────────

        fun connect(wsUrl: String) {
            activeWsUrl = wsUrl
            retryDelayMs = INITIAL_RETRY_DELAY_MS
            openSocket(wsUrl)
        }

        fun disconnect() {
            activeWsUrl = null // prevent reconnect loop
            webSocket?.close(1000, "User logged out")
            webSocket = null
            Log.d(TAG, "WebSocket disconnected")
        }

        // ── Internal ──────────────────────────────────────────────────────────────

        private fun openSocket(wsUrl: String) {
            val request = Request.Builder().url(wsUrl).build()
            webSocket = okHttpClient.newWebSocket(request, Listener())
            Log.d(TAG, "WebSocket connecting to $wsUrl")
        }

        private fun scheduleReconnect() {
            val url = activeWsUrl ?: return // null means user logged out — do not reconnect
            scope.launch {
                Log.d(TAG, "WebSocket reconnecting in ${retryDelayMs}ms")
                delay(retryDelayMs)
                retryDelayMs = minOf(retryDelayMs * 2, MAX_RETRY_DELAY_MS)
                if (activeWsUrl != null) openSocket(url)
            }
        }

        private fun handleMessage(text: String) {
            scope.launch {
                try {
                    val event = gson.fromJson(text, WsEvent::class.java)
                    if (event.type == "NEW_BOOKING" || event.type == "STATUS_CHANGED") {
                        val dto = gson.fromJson(event.data, BookingDto::class.java)
                        if (dto.id.isNotEmpty()) {
                            bookingDao.upsert(dto.toEntity(gson))
                            Log.d(TAG, "WebSocket upserted booking ${dto.id} (${event.type})")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "WebSocket message parse error: ${e.message}")
                }
            }
        }

        // ── Listener ──────────────────────────────────────────────────────────────

        private inner class Listener : WebSocketListener() {
            override fun onOpen(
                webSocket: WebSocket,
                response: Response,
            ) {
                retryDelayMs = INITIAL_RETRY_DELAY_MS
                Log.d(TAG, "WebSocket connected")
            }

            override fun onMessage(
                webSocket: WebSocket,
                text: String,
            ) {
                handleMessage(text)
            }

            override fun onClosed(
                webSocket: WebSocket,
                code: Int,
                reason: String,
            ) {
                Log.d(TAG, "WebSocket closed: code=$code reason=$reason")
                if (code != 1000) scheduleReconnect()
            }

            override fun onFailure(
                webSocket: WebSocket,
                t: Throwable,
                response: Response?,
            ) {
                Log.e(TAG, "WebSocket failure: ${t.message}")
                scheduleReconnect()
            }
        }

        // ── Constants ─────────────────────────────────────────────────────────────

        companion object {
            private const val TAG = "BookingWebSocket"
            private const val INITIAL_RETRY_DELAY_MS = 1_000L
            private const val MAX_RETRY_DELAY_MS = 30_000L
        }
    }
