
package com.chorly.app.data.family

import kotlinx.serialization.Serializable

@Serializable
data class CreateFamilyRequest(
    val name: String
)

@Serializable
data class FamilyResponse(
    val familyGroupId: Long,
    val name: String,
    val ownerId: Long,
    val inviteCode: String? = null,
    val createdAt: String
)

@Serializable
data class FamilyMemberResponse(
    val userId: Long,
    val email: String,
    val name: String,
    val role: String,
    val roleDisplayName: String? = null,
    val isOwner: Boolean,
    val familyJoinedAt: String
)

@Serializable
data class FamilyRatingResponse(
    val userId: Long,
    val name: String,
    val roleDisplayName: String? = null,
    val points: Int,
    val rank: Int
)

// Ответ сервера при проверке кода приглашения
@Serializable
data class FamilyJoinPreviewResponse(
    val familyGroupId: Long,
    val name: String,
    val memberCount: Int
)

// Запрос на вступление в семью
@Serializable
data class JoinFamilyRequest(
    val inviteCode: String
)
