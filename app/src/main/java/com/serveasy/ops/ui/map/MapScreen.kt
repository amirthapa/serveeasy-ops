package com.serveasy.ops.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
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
    viewModel: MapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showRationaleDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
        if (!granted) showRationaleDialog = true
    }

    // Request permission on first composition if not already granted
    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (alreadyGranted) {
            viewModel.onPermissionResult(true)
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Fetch last known location once permission is confirmed
    @SuppressLint("MissingPermission")
    LaunchedEffect(uiState.permissionGranted) {
        if (uiState.permissionGranted) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.onLocationUpdate(LatLng(location.latitude, location.longitude))
                    }
                }
        }
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            title = { Text("Location Permission Required") },
            text = { Text("Location access is needed to show your position on the map. Please enable it in Settings.") },
            confirmButton = {
                TextButton(onClick = {
                    showRationaleDialog = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showRationaleDialog = false }) { Text("Cancel") }
            }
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
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            MapContent(
                uiState = uiState,
                onBookingClick = onBookingClick
            )
        }
    }
}

@Composable
private fun MapContent(
    uiState: MapUiState,
    onBookingClick: (String) -> Unit
) {
    val cameraPositionState = rememberCameraPositionState {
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
        cameraPositionState = cameraPositionState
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
                }
            )
        }

        // Staff location marker
        uiState.userLocation?.let { loc ->
            Marker(
                state = rememberMarkerState(position = loc),
                title = "My Location",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
            )
        }
    }
}

private fun BookingStatus.markerHue(): Float = when (this) {
    BookingStatus.PENDING     -> BitmapDescriptorFactory.HUE_YELLOW
    BookingStatus.CONFIRMED   -> BitmapDescriptorFactory.HUE_AZURE
    BookingStatus.IN_PROGRESS -> BitmapDescriptorFactory.HUE_ORANGE
    BookingStatus.COMPLETED   -> BitmapDescriptorFactory.HUE_GREEN
    BookingStatus.CANCELLED   -> BitmapDescriptorFactory.HUE_RED
}
