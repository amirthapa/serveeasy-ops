package com.serveasy.ops.catalogue

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import com.serveasy.ops.BuildConfig
import com.serveasy.ops.data.local.dao.PendingActionDao
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.data.security.TokenStore
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wires up the three Flutter ↔ native channels on a cached [FlutterEngine].
 *
 * Channel layout:
 *   serveeasy/auth        — MethodChannel  — Flutter requests token + base URL
 *   serveeasy/events      — MethodChannel  — Flutter notifies when a service is saved
 *   serveeasy/connectivity — EventChannel  — Native streams connectivity + pending count
 */
object CatalogueBridge {
    const val ENGINE_ID = "catalogue_flutter_engine"

    private const val CHANNEL_AUTH = "serveeasy/auth"
    private const val CHANNEL_EVENTS = "serveeasy/events"
    private const val CHANNEL_CONNECTIVITY = "serveeasy/connectivity"

    // Coroutine scope lives as long as the app process (Application-level lifetime).
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Tracks the host app's current dark-mode preference so Flutter can mirror it.
    private val isDarkFlow = MutableStateFlow(false)

    /** Called from MainActivity whenever the user toggles the theme. */
    fun updateTheme(isDark: Boolean) {
        scope.launch { isDarkFlow.emit(isDark) }
    }

    fun setupChannels(
        flutterEngine: FlutterEngine,
        context: Context,
        tokenStore: TokenStore,
        pendingActionDao: PendingActionDao,
        bookingRepository: BookingRepository,
    ) {
        val messenger = flutterEngine.dartExecutor.binaryMessenger

        setupAuthChannel(messenger, tokenStore)
        setupEventsChannel(messenger, bookingRepository)
        setupConnectivityChannel(messenger, context, pendingActionDao)
    }

    // ── Auth channel (request / response) ────────────────────────────────────

    private fun setupAuthChannel(
        messenger: io.flutter.plugin.common.BinaryMessenger,
        tokenStore: TokenStore,
    ) {
        MethodChannel(messenger, CHANNEL_AUTH).setMethodCallHandler { call, result ->
            when (call.method) {
                "getToken" -> result.success(tokenStore.getToken())
                "getBaseUrl" -> result.success(BuildConfig.BASE_URL)
                else -> result.notImplemented()
            }
        }
    }

    // ── Events channel (Flutter → native callbacks) ────────────────────────────

    private fun setupEventsChannel(
        messenger: io.flutter.plugin.common.BinaryMessenger,
        bookingRepository: BookingRepository,
    ) {
        MethodChannel(messenger, CHANNEL_EVENTS).setMethodCallHandler { call, result ->
            when (call.method) {
                "serviceSaved" -> {
                    Firebase.analytics.logEvent("service_saved", null)
                    // Refresh dashboard booking counts so the native side stays in sync
                    scope.launch { bookingRepository.syncFromNetwork() }
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
    }

    // ── Connectivity + pending count stream ────────────────────────────────────

    private fun setupConnectivityChannel(
        messenger: io.flutter.plugin.common.BinaryMessenger,
        context: Context,
        pendingActionDao: PendingActionDao,
    ) {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val connectedFlow = MutableStateFlow(isCurrentlyConnected(connectivityManager))

        val networkCallback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch { connectedFlow.emit(true) }
                }

                override fun onLost(network: Network) {
                    scope.launch { connectedFlow.emit(false) }
                }
            }

        connectivityManager.registerNetworkCallback(
            NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build(),
            networkCallback,
        )

        EventChannel(messenger, CHANNEL_CONNECTIVITY).setStreamHandler(
            object : EventChannel.StreamHandler {
                private var job: Job? = null

                override fun onListen(
                    arguments: Any?,
                    events: EventChannel.EventSink,
                ) {
                    job =
                        scope.launch {
                            combine(
                                connectedFlow,
                                pendingActionDao.observeCount(),
                                isDarkFlow,
                            ) { connected, pendingCount, isDark ->
                                mapOf(
                                    "connected" to connected,
                                    "pendingCount" to pendingCount,
                                    "isDark" to isDark,
                                )
                            }.collect { data ->
                                withContext(Dispatchers.Main) {
                                    events.success(data)
                                }
                            }
                        }
                }

                override fun onCancel(arguments: Any?) {
                    job?.cancel()
                    job = null
                }
            },
        )
    }

    private fun isCurrentlyConnected(cm: ConnectivityManager): Boolean {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
