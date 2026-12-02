package com.serveasy.ops.ui.dashboard

data class DashboardUiState(
    val pendingCount: Int = 0,
    val confirmedCount: Int = 0,
    val inProgressCount: Int = 0,
    val lastSyncedAt: Long? = null,
    val isRefreshing: Boolean = false,
    val error: String? = null
)
