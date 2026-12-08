package com.chorly.app.data.family

import kotlinx.serialization.Serializable

@Serializable
data class PointsHistoryResponse(
    val taskId: Long,
    val name: String,
    val assigneeId: Long? = null,
    val points: Int,
    val completedAt: String
)
