package com.chorly.app.data.auth

import kotlinx.serialization.Serializable

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String
)

@Serializable
data class AuthTokensResponse(
    val accessToken: String,
    val refreshToken: String
)