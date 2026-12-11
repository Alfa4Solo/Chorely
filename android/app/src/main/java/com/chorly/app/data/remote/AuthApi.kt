
package com.chorly.app.data.remote

import com.chorly.app.data.auth.UserProfileResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Serializable
data class MagicLinkRequest(
    val email: String
)

@Serializable
data class UpdateUserRequest(
    val name: String
)

class AccountDeletionException(val status: HttpStatusCode, message: String) : IllegalStateException(message)

@Serializable
private data class AccountDeletionError(val message: String? = null)

private val deletionErrorJson = Json { ignoreUnknownKeys = true }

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

    suspend fun deleteAccount(successorUserId: Long?) {
        val response = client.delete("auth/me") {
            successorUserId?.let { parameter("successorUserId", it) }
        }
        if (response.status == HttpStatusCode.NoContent) return

        val responseText = response.bodyAsText()
        val message = runCatching { deletionErrorJson.decodeFromString<AccountDeletionError>(responseText) }
            .getOrNull()?.message?.takeIf { it.isNotBlank() }
        throw AccountDeletionException(
            response.status,
            message ?: "Не удалось удалить аккаунт (HTTP " + response.status.value + ")."
        )
    }

    suspend fun updateName(name: String): UserProfileResponse {
        return client.patch("auth/me") {
            contentType(ContentType.Application.Json)
            setBody(UpdateUserRequest(name = name.trim()))
        }.body()
    }
}
