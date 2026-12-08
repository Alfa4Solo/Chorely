package com.chorly.app.data.auth

import kotlinx.serialization.Serializable

@Serializable
data class UserProfileResponse(
    val userId: Long,
    val email: String,
    val name: String,
    val role: String,
    val roleDisplayName: String? = null,
    val familyGroupId: Long? = null,
    val createdAt: String? = null
)
