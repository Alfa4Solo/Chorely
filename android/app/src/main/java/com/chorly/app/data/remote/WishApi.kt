package com.chorly.app.data.remote

import com.chorly.app.data.wishes.CreateWishRequest
import com.chorly.app.data.wishes.WishResponse
import com.chorly.app.data.wishes.UpdateWishRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject

class WishApi @Inject constructor(
    private val client: HttpClient
) {

    // Получить желания семьи
    suspend fun getWishes(
        familyGroupId: Long
    ): List<WishResponse> {
        return client.get("wishes") {
            parameter("family_id", familyGroupId)
        }.body()
    }

    // Создать желание.
    // Ответ POST не разбираем как WishResponse:
    // после создания ViewModel отдельно загружает список через GET.
    suspend fun createWish(
        request: CreateWishRequest
    ) {
        client.post("wishes") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    // Изменить своё желание, пока оно находится на проверке.
    suspend fun updateWish(
        wishId: Long,
        request: UpdateWishRequest
    ): WishResponse {
        return client.patch("wishes/$wishId") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    // Купить одобренное желание за личные звёзды пользователя.
    suspend fun buyWish(wishId: Long): WishResponse {
        return client.post("wishes/$wishId/buy").body()
    }

    // Одобрить желание (для родителя)
    suspend fun approveWish(wishId: Long): WishResponse {
        return client.patch("wishes/$wishId/approve").body()
    }

    // Отклонить желание (для родителя)
    suspend fun rejectWish(wishId: Long): WishResponse {
        return client.patch("wishes/$wishId/reject").body()
    }
}