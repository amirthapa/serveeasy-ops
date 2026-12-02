package com.serveasy.ops.data.mock

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest

/**
 * Local HTTP mock server (OkHttp MockWebServer) that runs on port 8080
 * in the `mock` build flavor only. It handles all API endpoints defined
 * in the assessment contract and simulates realistic responses + errors.
 *
 * Start: ServeEasyApp.onCreate() — mock flavor only
 * Stop:  ServeEasyApp.onTerminate()
 */
class MockApiServer {

    private val server = MockWebServer()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Holds the active WebSocket so we can push events to the client
    @Volatile
    private var activeWebSocket: WebSocket? = null

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    fun start() {
        try {
            server.dispatcher = MockDispatcher()
            server.start(PORT)
            Log.d(TAG, "MockApiServer started on port $PORT — base URL: ${server.url("/")}")
            startWebSocketEventLoop()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MockApiServer: ${e.message}")
        }
    }

    fun stop() {
        scope.cancel()
        activeWebSocket?.close(1000, "Server shutting down")
        try {
            server.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down MockApiServer: ${e.message}")
        }
    }

    // ── WebSocket Event Loop ───────────────────────────────────────────────────

    /**
     * Sends a simulated STATUS_CHANGED event every 15 seconds to any connected
     * WebSocket client, so the booking list refreshes without pull-to-refresh.
     */
    private fun startWebSocketEventLoop() {
        scope.launch {
            var toggle = false
            while (true) {
                delay(15_000L)
                val ws = activeWebSocket ?: continue
                val event = if (toggle) WS_EVENT_STATUS_CHANGED else WS_EVENT_NEW_BOOKING
                ws.send(event)
                toggle = !toggle
                Log.d(TAG, "MockWebSocket: sent event")
            }
        }
    }

    // ── Dispatcher ────────────────────────────────────────────────────────────

    private inner class MockDispatcher : Dispatcher() {

        override fun dispatch(request: RecordedRequest): MockResponse {
            val path = request.path ?: return response404()
            val method = request.method ?: return response404()

            // Strip query string for path matching
            val cleanPath = path.substringBefore("?")

            return when {
                // ── Auth ──────────────────────────────────────────────────────
                method == "POST" && cleanPath == "/auth/login" ->
                    handleLogin(request)

                // ── Bookings ──────────────────────────────────────────────────
                method == "GET" && cleanPath == "/admin/bookings" ->
                    handleGetBookings(path)

                method == "GET" && cleanPath.matches(BOOKING_BY_ID) ->
                    handleGetBookingById(cleanPath.bookingId())

                method == "PATCH" && cleanPath.matches(BOOKING_STATUS) ->
                    handleUpdateStatus(cleanPath.bookingId(), request)

                // ── Staff & Devices ───────────────────────────────────────────
                method == "POST" && cleanPath == "/staff/location" ->
                    jsonResponse(200, """{"success":true}""")

                method == "POST" && cleanPath == "/devices" ->
                    jsonResponse(200, """{"success":true}""")

                // ── Services ──────────────────────────────────────────────────
                method == "GET" && cleanPath == "/services" ->
                    jsonResponse(200, SERVICES_LIST_JSON)

                method == "POST" && cleanPath == "/services" ->
                    handleCreateService(request)

                method == "PUT" && cleanPath.matches(SERVICE_BY_ID) ->
                    handleUpdateService(cleanPath.serviceId(), request)

                method == "PATCH" && cleanPath.matches(SERVICE_ACTIVE) ->
                    handleToggleActive(cleanPath.serviceId(), request)

                // ── WebSocket upgrade ─────────────────────────────────────────
                cleanPath == "/ws/admin/bookings" ->
                    handleWebSocket()

                // ── Error simulation: specific path triggers 500 ──────────────
                cleanPath == "/simulate/error" ->
                    jsonResponse(500, """{"error":"Internal server error"}""")

                // ── Fallback ──────────────────────────────────────────────────
                else -> response404()
            }
        }
    }

    // ── Handler functions ─────────────────────────────────────────────────────

    private fun handleLogin(request: RecordedRequest): MockResponse {
        val body = request.body.readUtf8()
        return when {
            body.contains("admin@test.com") && body.contains("password") ->
                jsonResponse(200, LOGIN_ADMIN_JSON)

            body.contains("staff@test.com") && body.contains("password") ->
                jsonResponse(200, LOGIN_STAFF_JSON)

            // Wrong role (e.g. customer account) → 403
            body.contains("customer@test.com") ->
                jsonResponse(403, """{"error":"Forbidden: insufficient role"}""")

            // Bad credentials → 401
            else ->
                jsonResponse(401, """{"error":"Invalid email or password"}""")
        }
    }

    private fun handleGetBookings(fullPath: String): MockResponse {
        val query = fullPath.substringAfter("?", "")
        val params = query.split("&").associate {
            val (k, v) = it.split("=") + listOf("") // safe split
            k to v
        }
        val statusFilter = params["status"]
        val bookings = when (statusFilter) {
            "PENDING"     -> """[$BOOKING_1_JSON]"""
            "CONFIRMED"   -> """[$BOOKING_2_JSON]"""
            "IN_PROGRESS" -> """[$BOOKING_3_JSON]"""
            else          -> """[$BOOKING_1_JSON,$BOOKING_2_JSON,$BOOKING_3_JSON]"""
        }
        return jsonResponse(200, """{"data":$bookings,"page":1,"total":3,"has_more":false}""")
    }

    private fun handleGetBookingById(id: String): MockResponse {
        val json = when (id) {
            "booking-1" -> BOOKING_1_JSON
            "booking-2" -> BOOKING_2_JSON
            "booking-3" -> BOOKING_3_JSON
            else        -> return response404()
        }
        return jsonResponse(200, json)
    }

    private fun handleUpdateStatus(bookingId: String, request: RecordedRequest): MockResponse {
        val body = request.body.readUtf8()

        // Simulate conflict: booking-3 is treated as already-updated on server
        if (bookingId == "booking-3") {
            return jsonResponse(409, """{"error":"Conflict: booking status was already changed by another user"}""")
        }

        // Simulate 400 for missing status field
        if (!body.contains("status")) {
            return jsonResponse(400, """{"error":"Bad request: status field is required"}""")
        }

        // Extract the requested new status and return an updated booking
        val newStatus = body
            .substringAfter("\"status\":")
            .trim()
            .removePrefix("\"")
            .substringBefore("\"")

        val updatedJson = BOOKING_1_JSON.replace("\"PENDING\"", "\"$newStatus\"")
        return jsonResponse(200, updatedJson)
    }

    private fun handleCreateService(request: RecordedRequest): MockResponse {
        val body = request.body.readUtf8()
        val name = body.substringAfter("\"name\":\"").substringBefore("\"").ifEmpty { "New Service" }
        return jsonResponse(
            201,
            """{"id":"service-${System.currentTimeMillis()}","name":"$name","description":"","price":0.0,"duration_minutes":60,"is_active":true}"""
        )
    }

    private fun handleUpdateService(serviceId: String, request: RecordedRequest): MockResponse {
        if (serviceId.isEmpty()) return response404()
        val body = request.body.readUtf8()
        val name = body.substringAfter("\"name\":\"").substringBefore("\"").ifEmpty { "Updated Service" }
        return jsonResponse(
            200,
            """{"id":"$serviceId","name":"$name","description":"","price":0.0,"duration_minutes":60,"is_active":true}"""
        )
    }

    private fun handleToggleActive(serviceId: String, request: RecordedRequest): MockResponse {
        if (serviceId.isEmpty()) return response404()
        val body = request.body.readUtf8()
        val isActive = body.contains("\"is_active\":true")
        return jsonResponse(
            200,
            """{"id":"$serviceId","name":"Service","description":"","price":0.0,"duration_minutes":60,"is_active":$isActive}"""
        )
    }

    private fun handleWebSocket(): MockResponse {
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: okhttp3.Response) {
                activeWebSocket = webSocket
                Log.d(TAG, "WebSocket client connected")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d(TAG, "WebSocket received: $text")
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                activeWebSocket = null
                webSocket.close(1000, null)
                Log.d(TAG, "WebSocket closing: $reason")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
                activeWebSocket = null
                Log.e(TAG, "WebSocket error: ${t.message}")
            }
        }
        return MockResponse().withWebSocketUpgrade(listener)
    }

    // ── Helper functions ──────────────────────────────────────────────────────

    private fun jsonResponse(code: Int, body: String): MockResponse =
        MockResponse()
            .setResponseCode(code)
            .addHeader("Content-Type", "application/json")
            .setBody(body)

    private fun response404(): MockResponse =
        jsonResponse(404, """{"error":"Not found"}""")

    // Extension helpers for extracting IDs from path strings
    private fun String.bookingId(): String =
        removePrefix("/admin/bookings/").substringBefore("/")

    private fun String.serviceId(): String =
        removePrefix("/services/").substringBefore("/")

    // ── Constants ─────────────────────────────────────────────────────────────

    companion object {
        private const val TAG = "MockApiServer"
        private const val PORT = 8080

        private val BOOKING_BY_ID = Regex("/admin/bookings/[^/]+")
        private val BOOKING_STATUS = Regex("/admin/bookings/[^/]+/status")
        private val SERVICE_BY_ID = Regex("/services/[^/]+")
        private val SERVICE_ACTIVE = Regex("/services/[^/]+/active")

        // ── Mock JSON Responses ───────────────────────────────────────────────

        private const val LOGIN_ADMIN_JSON = """
            {
              "access_token": "mock-admin-jwt-token-abc123",
              "expires_in": 3600,
              "user": {
                "id": "user-1",
                "name": "Admin User",
                "email": "admin@test.com",
                "role": "ADMIN"
              }
            }
        """

        private const val LOGIN_STAFF_JSON = """
            {
              "access_token": "mock-staff-jwt-token-def456",
              "expires_in": 3600,
              "user": {
                "id": "user-2",
                "name": "Staff Member",
                "email": "staff@test.com",
                "role": "STAFF"
              }
            }
        """

        private const val BOOKING_1_JSON = """
            {
              "id": "booking-1",
              "customer_name": "John Doe",
              "customer_phone": "+977-9841000001",
              "service_name": "Plumbing Fix",
              "service_slot": "2026-12-02 10:00-11:00",
              "address": "123 Durbar Marg, Kathmandu",
              "lat": 27.7050,
              "lng": 85.3140,
              "notes": "Leaking pipe under the kitchen sink",
              "status": "PENDING",
              "status_history": [
                {"status":"PENDING","changed_at":"2026-12-02T09:00:00Z","changed_by":"system"}
              ],
              "last_updated": "2026-12-02T09:00:00Z"
            }
        """

        private const val BOOKING_2_JSON = """
            {
              "id": "booking-2",
              "customer_name": "Jane Smith",
              "customer_phone": "+977-9841000002",
              "service_name": "AC Repair",
              "service_slot": "2026-12-02 13:00-14:00",
              "address": "45 Thamel, Kathmandu",
              "lat": 27.7150,
              "lng": 85.3123,
              "notes": null,
              "status": "CONFIRMED",
              "status_history": [
                {"status":"PENDING","changed_at":"2026-12-02T08:00:00Z","changed_by":"system"},
                {"status":"CONFIRMED","changed_at":"2026-12-02T08:30:00Z","changed_by":"admin@test.com"}
              ],
              "last_updated": "2026-12-02T08:30:00Z"
            }
        """

        private const val BOOKING_3_JSON = """
            {
              "id": "booking-3",
              "customer_name": "Bob Wilson",
              "customer_phone": "+977-9841000003",
              "service_name": "Electrical Work",
              "service_slot": "2026-12-02 15:00-16:00",
              "address": "78 Patan Dhoka, Lalitpur",
              "lat": 27.6727,
              "lng": 85.3176,
              "notes": "Replace faulty switch panel",
              "status": "IN_PROGRESS",
              "status_history": [
                {"status":"PENDING","changed_at":"2026-12-02T07:00:00Z","changed_by":"system"},
                {"status":"CONFIRMED","changed_at":"2026-12-02T07:30:00Z","changed_by":"admin@test.com"},
                {"status":"IN_PROGRESS","changed_at":"2026-12-02T14:00:00Z","changed_by":"staff@test.com"}
              ],
              "last_updated": "2026-12-02T14:00:00Z"
            }
        """

        private const val SERVICES_LIST_JSON = """
            [
              {
                "id": "service-1",
                "name": "Plumbing Fix",
                "description": "Full plumbing inspection and repair",
                "price": 1500.0,
                "duration_minutes": 60,
                "is_active": true
              },
              {
                "id": "service-2",
                "name": "AC Repair",
                "description": "Air conditioner diagnosis and repair",
                "price": 2500.0,
                "duration_minutes": 90,
                "is_active": true
              }
            ]
        """

        // ── WebSocket Event Payloads ───────────────────────────────────────────

        private const val WS_EVENT_STATUS_CHANGED = """
            {
              "type": "STATUS_CHANGED",
              "data": {
                "id": "booking-1",
                "customer_name": "John Doe",
                "customer_phone": "+977-9841000001",
                "service_name": "Plumbing Fix",
                "service_slot": "2026-12-02 10:00-11:00",
                "address": "123 Durbar Marg, Kathmandu",
                "lat": 27.7050,
                "lng": 85.3140,
                "notes": "Leaking pipe under the kitchen sink",
                "status": "CONFIRMED",
                "status_history": [
                  {"status":"PENDING","changed_at":"2026-12-02T09:00:00Z","changed_by":"system"},
                  {"status":"CONFIRMED","changed_at":"2026-12-02T09:15:00Z","changed_by":"admin@test.com"}
                ],
                "last_updated": "2026-12-02T09:15:00Z"
              }
            }
        """

        private const val WS_EVENT_NEW_BOOKING = """
            {
              "type": "NEW_BOOKING",
              "data": {
                "id": "booking-4",
                "customer_name": "Alice Kumar",
                "customer_phone": "+977-9841000004",
                "service_name": "Deep Cleaning",
                "service_slot": "2026-12-02 17:00-19:00",
                "address": "12 New Road, Kathmandu",
                "lat": 27.7042,
                "lng": 85.3148,
                "notes": null,
                "status": "PENDING",
                "status_history": [
                  {"status":"PENDING","changed_at":"2026-12-02T09:30:00Z","changed_by":"system"}
                ],
                "last_updated": "2026-12-02T09:30:00Z"
              }
            }
        """
    }
}
