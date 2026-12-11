
package com.chorly.app.data.wishes

import com.chorly.app.data.remote.NullableAuthorIdSerializer
import kotlinx.serialization.Serializable

@Serializable
data class CreateWishRequest(
    val familyGroupId: Long,
    val title: String,
    val description: String? = null,
    val price: Int
)

@Serializable
data class WishResponse(
    val wishId: Long,
    val familyGroupId: Long,
    @Serializable(with = NullableAuthorIdSerializer::class)
    val createdBy: Long?,
    val title: String,
    val description: String? = null,
    val price: Int,
    val status: String,
    val approvedBy: Long? = null,
    val createdAt: String = "",
    val purchasedAt: String? = null,
    val fulfilledAt: String? = null
)


@Serializable
data class UpdateWishRequest(
    val title: String,
    val description: String? = null,
    val price: Int
)
