package com.serveasy.ops.ui.dashboard

import com.serveasy.ops.domain.model.UserRole

data class DashboardUiState(
    val pendingCount: Int = 0,
    val confirmedCount: Int = 0,
    val inProgressCount: Int = 0,
    val lastSyncedAt: Long? = null,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val userRole: UserRole? = null,
    val isLoggedOut: Boolean = false,
)
