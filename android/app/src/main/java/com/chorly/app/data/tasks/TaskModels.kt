
package com.chorly.app.data.tasks

import com.chorly.app.data.remote.NullableAuthorIdSerializer
import kotlinx.serialization.Serializable

@Serializable
data class CreateTaskRequest(
    val familyGroupId: Long,
    val name: String,
    val points: Int,
    val assigneeId: Long? = null,
    val description: String? = null,
    val dueAt: String? = null
)

@Serializable
data class TaskResponse(
    val taskId: Long,
    val familyGroupId: Long,
    @Serializable(with = NullableAuthorIdSerializer::class)
    val creatorId: Long?,
    val assigneeId: Long? = null,
    val name: String,
    val description: String? = null,
    val status: String,
    val points: Int,
    val dueAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)
