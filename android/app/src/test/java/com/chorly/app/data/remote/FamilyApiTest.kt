package com.chorly.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyApiTest {
    @Test
    fun deleteFamilySendsConfirmedDelete() {
        createClient { request ->
            assertEquals("DELETE", request.method)
            assertEquals("/api/families/42", request.url.encodedPath)
            assertEquals("true", request.url.queryParameter("confirmDeletion"))
            response(request, 204)
        }.use { client ->
            runBlocking { FamilyApi(client).deleteFamily(42) }
        }
    }

    @Test
    fun deleteFamilyReportsMethodNotAllowedFromOlderServer() {
        createClient { request -> response(request, 405) }.use { client ->
            val error = assertThrows(FamilyApiException::class.java) {
                runBlocking { FamilyApi(client).deleteFamily(42) }
            }
            assertTrue(error.message.orEmpty().contains("HTTP 405"))
        }
    }

    @Test
    fun updateMemberRoleSurfacesOwnerConflict() {
        val message = "Сначала передайте права другому родителю"
        createClient { request ->
            assertEquals("PATCH", request.method)
            assertEquals("/api/families/42/members/7/role", request.url.encodedPath)
            response(request, 409, """{"code":"OWNER_MUST_BE_PARENT","message":"$message"}""")
        }.use { client ->
            val error = assertThrows(FamilyApiException::class.java) {
                runBlocking { FamilyApi(client).updateMemberRole(42, 7, "child") }
            }
            assertEquals("OWNER_MUST_BE_PARENT", error.code)
            assertEquals(message, error.message)
        }
    }

    private fun createClient(respond: (Request) -> Response): HttpClient = HttpClient(OkHttp) {
        defaultRequest { url("https://example.test/api/") }
        install(ContentNegotiation) { json() }
        engine { addInterceptor { chain -> respond(chain.request()) } }
    }

    private fun response(request: Request, status: Int, body: String = ""): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(status)
        .message(
            when (status) {
                204 -> "No Content"
                409 -> "Conflict"
                else -> "Method Not Allowed"
            }
        )
        .body(body.toResponseBody())
        .build()
}
