package com.chorly.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data class MagicLinkRequest(
    val email: String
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
}

