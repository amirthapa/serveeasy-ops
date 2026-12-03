package com.serveasy.ops.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.serveasy.ops.domain.model.BookingStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    onBookingClick: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    // Tracks whether we've already attempted the request this session
    var permissionRequested by remember { mutableStateOf(false) }
    var showRationaleDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionRequested = true
        if (granted) {
            viewModel.onPermissionResult(true)
        } else {
            // shouldShowRequestPermissionRationale returns false ONLY when the user
            // ticked "Don't ask again" (or on the very first request before any denial).
            // After a first denial it returns true. We use permissionRequested to tell
            // apart "first request ever" (false before launch) vs "came back false after denial".
            val isPermanentlyDenied = activity != null &&
                !activity.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
            if (isPermanentlyDenied) {
                viewModel.onPermissionPermanentlyDenied()
                showSettingsDialog = true
            } else {
                viewModel.onPermissionResult(false)
                showRationaleDialog = true
            }
        }
    }

    // Request permission on first composition
    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (alreadyGranted) {
            viewModel.onPermissionResult(true)
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Fetch a FRESH location fix once permission is confirmed.
    // getCurrentLocation() forces the device to get a new GPS/network fix,
    // unlike lastLocation which may be null on emulators or return stale data.
    @SuppressLint("MissingPermission")
    LaunchedEffect(uiState.permissionGranted) {
        if (uiState.permissionGranted) {
            val cts = CancellationTokenSource()
            LocationServices.getFusedLocationProviderClient(context)
                .getCurrentLocation(
                    CurrentLocationRequest.Builder()
                        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                        .build(),
                    cts.token,
                )
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.onLocationUpdate(LatLng(location.latitude, location.longitude))
                    }
                }
        }
    }

    // "Denied once" — explain why we need it, offer to try again
    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            title = { Text("Location permission needed") },
            text = { Text("Your location is shown on the map so dispatchers can track the active booking. Tap 'Allow' to grant access.") },
            confirmButton = {
                TextButton(onClick = {
                    showRationaleDialog = false
                    permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }) { Text("Allow") }
            },
            dismissButton = {
                TextButton(onClick = { showRationaleDialog = false }) { Text("Not now") }
            },
        )
    }

    // "Don't ask again" — must send user to system settings
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Location permission blocked") },
            text = { Text("Location access was permanently denied. Open Settings and enable the Location permission to use this feature.") },
            confirmButton = {
                TextButton(onClick = {
                    showSettingsDialog = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        },
                    )
                }) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Map") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Permission denied banner — shown below the TopAppBar
            if (!uiState.permissionGranted) {
                val (message, action, onClick) = when {
                    uiState.permissionPermanentlyDenied -> Triple(
                        "Location blocked — open Settings to enable",
                        "Settings",
                        {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                },
                            )
                        },
                    )
                    else -> Triple(
                        "Location unavailable — markers show booking addresses only",
                        "Allow",
                        { permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.LocationOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClick) {
                        Text(action, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            Box(Modifier.fillMaxSize()) {
                MapContent(uiState = uiState, onBookingClick = onBookingClick)
            }
        }
    }
}

@Composable
private fun MapContent(
    uiState: MapUiState,
    onBookingClick: (String) -> Unit,
) {
    val cameraPositionState =
        rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(LatLng(27.7, 85.3), 12f) // Default: Kathmandu
        }

    // Animate camera to user location when it first arrives
    LaunchedEffect(uiState.userLocation) {
        uiState.userLocation?.let { loc ->
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(loc, 14f))
        }
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
    ) {
        // Booking markers — one per booking with valid coordinates
        uiState.todayBookings.forEach { booking ->
            Marker(
                state = rememberMarkerState(position = LatLng(booking.lat, booking.lng)),
                title = booking.customerName,
                snippet = booking.serviceName,
                icon = BitmapDescriptorFactory.defaultMarker(booking.status.markerHue()),
                onClick = {
                    onBookingClick(booking.id)
                    true
                },
            )
        }

        // Staff location marker
        uiState.userLocation?.let { loc ->
            Marker(
                state = rememberMarkerState(position = loc),
                title = "My Location",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE),
            )
        }
    }
}

private fun BookingStatus.markerHue(): Float =
    when (this) {
        BookingStatus.PENDING -> BitmapDescriptorFactory.HUE_YELLOW
        BookingStatus.CONFIRMED -> BitmapDescriptorFactory.HUE_AZURE
        BookingStatus.IN_PROGRESS -> BitmapDescriptorFactory.HUE_ORANGE
        BookingStatus.COMPLETED -> BitmapDescriptorFactory.HUE_GREEN
        BookingStatus.CANCELLED -> BitmapDescriptorFactory.HUE_RED
    }
