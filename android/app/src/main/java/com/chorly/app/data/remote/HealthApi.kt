package com.chorly.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import javax.inject.Inject

class HealthApi @Inject constructor(
    private val client: HttpClient
) {
    suspend fun checkHealth(): Boolean {
        val response = client.get("health")

        return response.status == HttpStatusCode.OK
    }
}