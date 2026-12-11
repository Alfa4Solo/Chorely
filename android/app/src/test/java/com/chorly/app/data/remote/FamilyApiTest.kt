package com.chorly.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.defaultRequest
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

    private fun createClient(respond: (Request) -> Response): HttpClient = HttpClient(OkHttp) {
        defaultRequest { url("https://example.test/api/") }
        engine { addInterceptor { chain -> respond(chain.request()) } }
    }

    private fun response(request: Request, status: Int): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(status)
        .message(if (status == 204) "No Content" else "Method Not Allowed")
        .body("".toResponseBody())
        .build()
}
