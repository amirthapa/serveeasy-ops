package com.serveasy.ops.domain.model

data class Service(
    val id: String,
    val name: String,
    val description: String,
    val price: Double,
    val durationMinutes: Int,
    val isActive: Boolean,
)
