package com.serveasy.ops

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.serveasy.ops.catalogue.CatalogueBridge
import com.serveasy.ops.data.local.dao.PendingActionDao
import com.serveasy.ops.data.mock.MockApiServer
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.data.security.TokenStore
import com.serveasy.ops.service.ServeEasyFirebaseService
import dagger.hilt.android.HiltAndroidApp
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterEngineCache
import io.flutter.embedding.engine.dart.DartExecutor
import javax.inject.Inject

@HiltAndroidApp
class ServeEasyApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    // Injected for the Flutter MethodChannel handlers
    @Inject lateinit var tokenStore: TokenStore

    @Inject lateinit var pendingActionDao: PendingActionDao

    @Inject lateinit var bookingRepository: BookingRepository

    // Null in staging — only instantiated in mock flavor
    private var mockApiServer: MockApiServer? = null

    override val workManagerConfiguration: Configuration
        get() =
            Configuration.Builder()
                .setWorkerFactory(workerFactory)
                .build()

    override fun onCreate() {
        super.onCreate()
        enableStrictModeInDebug()
        createNotificationChannels()
        startMockServerIfNeeded()
        initFlutterEngine()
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
                NotificationManager.IMPORTANCE_HIGH,
            ),
            NotificationChannel(
                ServeEasyFirebaseService.CHANNEL_CANCELLED,
                "Booking Cancellations",
                NotificationManager.IMPORTANCE_HIGH,
            ),
        ).forEach { manager.createNotificationChannel(it) }
    }

    /**
     * Pre-warms a [FlutterEngine] and caches it so [FlutterCatalogueScreen] can
     * launch instantly without a cold-start delay.
     * Channels are set up here so they are ready before Flutter code runs.
     */
    private fun initFlutterEngine() {
        val engine =
            FlutterEngine(this).apply {
                dartExecutor.executeDartEntrypoint(
                    DartExecutor.DartEntrypoint.createDefault(),
                )
            }
        CatalogueBridge.setupChannels(engine, this, tokenStore, pendingActionDao, bookingRepository)
        FlutterEngineCache.getInstance().put(CatalogueBridge.ENGINE_ID, engine)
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
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build(),
            )
        }
    }
}
