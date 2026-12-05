
package com.chorly.app.data.remote

import com.chorly.app.data.auth.UserProfileResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data class MagicLinkRequest(
    val email: String
)

@Serializable
data class UpdateUserRequest(
    val name: String
)

class AuthApi @Inject constructor(
    private val client: HttpClient
) {
    suspend fun sendMagicLink(email: String): Boolean {
        val response = client.post("auth/magic-link") {
            contentType(ContentType.Application.Json)
            setBody(MagicLinkRequest(email))
        }

        return response.status.value in 200..299
    }

    suspend fun getCurrentUser(): UserProfileResponse {
        return client.get("auth/me").body()
    }

    suspend fun updateName(name: String): UserProfileResponse {
        return client.patch("auth/me") {
            contentType(ContentType.Application.Json)
            setBody(UpdateUserRequest(name = name.trim()))
        }.body()
    }
}
