package com.serveasy.ops.ui.dashboard

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.serveasy.ops.BuildConfig
import com.serveasy.ops.domain.model.UserRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToBookings: () -> Unit,
    onNavigateToMap: () -> Unit,
    onNavigateToCatalogue: () -> Unit,
    onToggleTheme: () -> Unit = {},
    onLogout: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = isSystemInDarkTheme()

    LaunchedEffect(uiState.error) {
        if (uiState.error != null) {
            snackbarHostState.showSnackbar(uiState.error!!)
            viewModel.clearError()
        }
    }

    // Navigate to login after logout is confirmed
    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) {
            viewModel.clearLoggedOut()
            onLogout()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (uiState.userRole) {
                                UserRole.ADMIN -> "ServeEasy Admin"
                                UserRole.STAFF -> "ServeEasy Staff"
                                null -> "ServeEasy Ops"
                            },
                            maxLines = 1,
                        )
                        Text(
                            text = syncedText(uiState.lastSyncedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                },
                actions = {
                    // Dark / light mode toggle
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDark) "Switch to light mode" else "Switch to dark mode",
                        )
                    }
                    // Logout
                    IconButton(onClick = viewModel::logout) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Logout",
                        )
                    }
                    // Debug-only test crash button — stripped from release builds by R8
                    if (BuildConfig.DEBUG) {
                        IconButton(onClick = {
                            runCatching { Firebase.crashlytics.recordException(RuntimeException("Test crash from debug build")) }
                            throw RuntimeException("Test crash — triggered from debug Dashboard")
                        }) {
                            Text("💥", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Booking Status",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatusCountCard(
                        label = "Pending",
                        count = uiState.pendingCount,
                        color = Color(0xFFFFC107),
                        modifier = Modifier.weight(1f),
                    )
                    StatusCountCard(
                        label = "Confirmed",
                        count = uiState.confirmedCount,
                        color = Color(0xFF2196F3),
                        modifier = Modifier.weight(1f),
                    )
                    StatusCountCard(
                        label = "In Progress",
                        count = uiState.inProgressCount,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Button(
                    onClick = onNavigateToBookings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("View All Bookings")
                }

                OutlinedButton(
                    onClick = onNavigateToMap,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Map")
                }

                // Service Catalogue is an admin-only feature — hidden from STAFF
                if (uiState.userRole == UserRole.ADMIN || uiState.userRole == null) {
                    OutlinedButton(
                        onClick = onNavigateToCatalogue,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Service Catalogue")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCountCard(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun syncedText(lastSyncedAt: Long?): String {
    if (lastSyncedAt == null) return "Not yet synced"
    val diffMinutes = (System.currentTimeMillis() - lastSyncedAt) / 60_000
    return when {
        diffMinutes < 1L -> "Synced just now"
        diffMinutes == 1L -> "Synced 1 min ago"
        else -> "Synced $diffMinutes min ago"
    }
}
