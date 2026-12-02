package com.serveasy.ops

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.serveasy.ops.data.mock.MockApiServer
import com.serveasy.ops.service.ServeEasyFirebaseService
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ServeEasyApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    // Null in staging — only instantiated in mock flavor
    private var mockApiServer: MockApiServer? = null

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        enableStrictModeInDebug()
        createNotificationChannels()
        startMockServerIfNeeded()
    }

    override fun onTerminate() {
        mockApiServer?.stop()
        super.onTerminate()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        listOf(
            NotificationChannel(
                ServeEasyFirebaseService.CHANNEL_NEW_BOOKING,
                "New Bookings",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                ServeEasyFirebaseService.CHANNEL_CANCELLED,
                "Booking Cancellations",
                NotificationManager.IMPORTANCE_HIGH
            )
        ).forEach { manager.createNotificationChannel(it) }
    }

    private fun startMockServerIfNeeded() {
        // BuildConfig.FLAVOR is "mock" or "staging" — set by productFlavors in build.gradle.kts
        if (BuildConfig.FLAVOR == "mock") {
            mockApiServer = MockApiServer().also { it.start() }
        }
    }

    private fun enableStrictModeInDebug() {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build()
            )
        }
    }
}
