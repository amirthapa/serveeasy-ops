package com.serveasy.ops.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.serveasy.ops.data.remote.api.BookingApi
import com.serveasy.ops.data.remote.api.LocationRequest
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.Instant
import javax.inject.Inject
import kotlin.coroutines.resume

@AndroidEntryPoint
class LocationForegroundService : Service() {

    @Inject
    lateinit var bookingApi: BookingApi

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var bookingId: String? = null

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        bookingId = intent?.getStringExtra(EXTRA_BOOKING_ID)
        Log.d(TAG, "Starting location sharing for booking $bookingId")

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        scope.launch {
            while (isActive) {
                postCurrentLocation()
                delay(LOCATION_INTERVAL_MS)
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        Log.d(TAG, "Location sharing stopped")
        super.onDestroy()
    }

    private suspend fun postCurrentLocation() {
        val bId = bookingId ?: return
        try {
            val location = getLastLocation() ?: return
            bookingApi.postLocation(
                LocationRequest(
                    lat = location.latitude,
                    lng = location.longitude,
                    booking_id = bId,
                    recorded_at = Instant.now().toString()
                )
            )
            Log.d(TAG, "Posted location (${location.latitude}, ${location.longitude}) for booking $bId")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to post location: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastLocation(): Location? = suspendCancellableCoroutine { cont ->
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location -> cont.resume(location) }
                .addOnFailureListener { cont.resume(null) }
        } catch (e: SecurityException) {
            Log.w(TAG, "Location permission not granted: ${e.message}")
            cont.resume(null)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Location Sharing",
            NotificationManager.IMPORTANCE_LOW
        )
        channel.description = "Active while sharing location for a booking in progress"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setContentTitle("Location sharing active")
            .setContentText("Your location is being shared for the active booking.")
            .setOngoing(true)
            .build()

    companion object {
        private const val TAG = "LocationForegroundService"
        private const val CHANNEL_ID = "location_sharing"
        private const val NOTIFICATION_ID = 1001
        private const val LOCATION_INTERVAL_MS = 60_000L
        const val EXTRA_BOOKING_ID = "bookingId"
    }
}
