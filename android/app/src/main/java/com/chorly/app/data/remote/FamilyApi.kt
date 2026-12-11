
package com.chorly.app.data.remote

import com.chorly.app.data.family.CreateFamilyRequest
import com.chorly.app.data.family.FamilyJoinPreviewResponse
import com.chorly.app.data.family.FamilyMemberResponse
import com.chorly.app.data.family.FamilyRatingResponse
import com.chorly.app.data.family.PointsHistoryResponse
import com.chorly.app.data.family.FamilyResponse
import com.chorly.app.data.family.JoinFamilyRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import io.ktor.client.request.patch

private val FamilyJson = Json {
    ignoreUnknownKeys = true
}

@Serializable
private data class FamilyApiError(
    val code: String? = null,
    val message: String? = null
)

class FamilyApiException(
    val code: String?,
    message: String
) : IllegalStateException(message)

class FamilyApi @Inject constructor(
    private val client: HttpClient
) {

    suspend fun createFamily(name: String): FamilyResponse {
        val response = client.post("families") {
            contentType(ContentType.Application.Json)
            setBody(CreateFamilyRequest(name = name))
        }

        val responseText = response.bodyAsText()

        if (response.status.value !in 200..299) {
            val apiError = try {
                FamilyJson.decodeFromString<FamilyApiError>(responseText)
            } catch (_: Exception) {
                null
            }

            val errorMessage = when (apiError?.code) {
                "ALREADY_IN_FAMILY" -> "Вы уже состоите в семье."
                else -> apiError?.message
                    ?: "Ошибка сервера: ${response.status.value}"
            }

            throw IllegalStateException(errorMessage)
        }

        if (responseText.isBlank()) {
            throw IllegalStateException("Сервер вернул пустой ответ")
        }

        return FamilyJson.decodeFromString(responseText)
    }

    suspend fun getFamily(familyGroupId: Long): FamilyResponse {
        return client.get("families/$familyGroupId").body()
    }

    suspend fun getMembers(
        familyGroupId: Long
    ): List<FamilyMemberResponse> {
        return client.get("families/$familyGroupId/members").body()
    }
    suspend fun updateMemberRole(
        familyGroupId: Long,
        userId: Long,
        role: String
    ) {
        val response = client.patch("families/$familyGroupId/members/$userId/role") {
            contentType(ContentType.Application.Json)
            setBody(UpdateMemberRoleRequest(role))
        }
        if (response.status.value !in 200..299) throwFamilyApiError(response)
    }

    suspend fun renameFamily(familyGroupId: Long, name: String): FamilyResponse {
        val response = client.patch("families/$familyGroupId") {
            contentType(ContentType.Application.Json)
            setBody(RenameFamilyRequest(name))
        }
        if (response.status.value !in 200..299) throwFamilyApiError(response)
        return response.body()
    }

    suspend fun leaveFamily(
        familyGroupId: Long,
        successorUserId: Long?,
        confirmDeletion: Boolean
    ) {
        val response = client.delete("families/$familyGroupId/members/me") {
            successorUserId?.let { parameter("successorUserId", it) }
            if (confirmDeletion) parameter("confirmDeletion", true)
        }
        checkFamilyRemoval(response)
    }

    suspend fun deleteFamily(familyGroupId: Long) {
        val response = client.delete("families/$familyGroupId") {
            parameter("confirmDeletion", true)
        }
        checkFamilyRemoval(response)
    }

    private suspend fun checkFamilyRemoval(response: HttpResponse) {
        if (response.status != HttpStatusCode.NoContent) throwFamilyApiError(response)
    }

    private suspend fun throwFamilyApiError(response: HttpResponse): Nothing {
        val responseText = response.bodyAsText()
        val error = runCatching { FamilyJson.decodeFromString<FamilyApiError>(responseText) }
            .getOrNull()
        val status = response.status.value
        val fallback = when (response.status) {
            HttpStatusCode.MethodNotAllowed, HttpStatusCode.NotFound ->
                "Действие недоступно на этой версии сервера (HTTP $status)."
            else -> "Не удалось выполнить действие с семьёй (HTTP $status)."
        }
        throw FamilyApiException(error?.code, error?.message?.takeIf { it.isNotBlank() } ?: fallback)
    }

    suspend fun getRating(
        familyGroupId: Long
    ): List<FamilyRatingResponse> {
        return client.get("families/$familyGroupId/rating").body()
    }

    suspend fun getPointsHistory(
        familyGroupId: Long
    ): List<PointsHistoryResponse> {
        return client.get("families/$familyGroupId/history").body()
    }

    suspend fun previewJoin(
        code: String
    ): FamilyJoinPreviewResponse {
        val normalizedCode = code.trim().uppercase()
        val response = client.get("families/join/$normalizedCode")
        val responseText = response.bodyAsText()

        if (response.status.value !in 200..299) {
            val apiError = try {
                FamilyJson.decodeFromString<FamilyApiError>(responseText)
            } catch (_: Exception) {
                null
            }

            throw IllegalStateException(
                apiError?.message ?: "Семья с таким кодом не найдена"
            )
        }

        if (responseText.isBlank()) {
            throw IllegalStateException("Сервер вернул пустой ответ")
        }

        return FamilyJson.decodeFromString(responseText)
    }

    suspend fun joinFamily(
        code: String
    ): FamilyMemberResponse {
        val response = client.post("families/join") {
            contentType(ContentType.Application.Json)
            setBody(
                JoinFamilyRequest(
                    inviteCode = code.trim().uppercase()
                )
            )
        }

        val responseText = response.bodyAsText()

        if (response.status.value !in 200..299) {
            val apiError = try {
                FamilyJson.decodeFromString<FamilyApiError>(responseText)
            } catch (_: Exception) {
                null
            }

            throw FamilyApiException(
                code = apiError?.code,
                message = apiError?.message
                    ?: "Не удалось присоединиться к семье"
            )
        }

        if (responseText.isBlank()) {
            throw IllegalStateException("Сервер вернул пустой ответ")
        }

        return FamilyJson.decodeFromString(responseText)
    }
}
@Serializable
private data class UpdateMemberRoleRequest(
    val role: String
)

@Serializable
private data class RenameFamilyRequest(
    val name: String
)
