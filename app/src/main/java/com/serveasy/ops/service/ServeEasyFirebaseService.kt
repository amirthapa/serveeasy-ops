package com.serveasy.ops.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.analytics.ktx.logEvent
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.Gson
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.remote.api.BookingApi
import com.serveasy.ops.data.remote.api.RegisterDeviceRequest
import com.serveasy.ops.data.repository.toEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ServeEasyFirebaseService : FirebaseMessagingService() {
    @Inject lateinit var bookingApi: BookingApi

    @Inject lateinit var bookingDao: BookingDao

    @Inject lateinit var gson: Gson

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ── Token registration ─────────────────────────────────────────────────────

    override fun onNewToken(token: String) {
        Log.d(TAG, "FCM token refreshed")
        scope.launch {
            runCatching {
                bookingApi.registerFcmToken(RegisterDeviceRequest(token))
                Log.d(TAG, "FCM token registered with server")
            }.onFailure {
                Log.w(TAG, "Failed to register FCM token: ${it.message}")
            }
        }
    }

    // ── Incoming messages ──────────────────────────────────────────────────────

    override fun onMessageReceived(message: RemoteMessage) {
        val bookingId = message.data["booking_id"] ?: return
        val type = message.data["type"] ?: return

        Log.d(TAG, "FCM message received: type=$type bookingId=$bookingId")

        // Fetch authoritative booking state and upsert into Room
        scope.launch {
            runCatching {
                val dto = bookingApi.getBookingById(bookingId)
                bookingDao.upsert(dto.toEntity(gson))
            }.onFailure {
                Log.w(TAG, "Failed to refresh booking from push: ${it.message}")
            }
        }

        showNotification(
            bookingId = bookingId,
            type = type,
            title = message.notification?.title,
            body = message.notification?.body,
        )

        runCatching {
            Firebase.analytics.logEvent("push_notification_received") {
                param("type", type)
                param("booking_id", bookingId)
            }
        }
    }

    // ── Notification ───────────────────────────────────────────────────────────

    private fun showNotification(
        bookingId: String,
        type: String,
        title: String?,
        body: String?,
    ) {
        val channelId = if (type == "BOOKING_CANCELLED") CHANNEL_CANCELLED else CHANNEL_NEW_BOOKING

        val deepLinkIntent =
            Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("serveeasy-ops://bookings/$bookingId")
                setPackage(packageName)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                bookingId.hashCode(),
                deepLinkIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val notification =
            NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title ?: "Booking update")
                .setContentText(body ?: "A booking has been updated.")
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(bookingId.hashCode(), notification)
    }

    companion object {
        private const val TAG = "ServeEasyFCM"
        const val CHANNEL_NEW_BOOKING = "new_booking"
        const val CHANNEL_CANCELLED = "booking_cancelled"
    }
}
