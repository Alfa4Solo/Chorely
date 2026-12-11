package com.chorly.app.data.remote

import com.chorly.app.data.tasks.TaskResponse
import com.chorly.app.data.wishes.WishResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class AuthApiAccountDeletionTest {
    @Test
    fun sendsAccountDeletionWithOptionalSuccessor() {
        for (successor in listOf(null, 17L)) {
            testClient(successor, HttpStatusCode.NoContent).use { client ->
                runBlocking { AuthApi(client).deleteAccount(successor) }
            }
        }
    }

    @Test
    fun ownershipConflictPreservesServerMessage() {
        val message = "Выбранный участник больше не может стать владельцем"
        testClient(
            17L,
            HttpStatusCode.Conflict,
            """{"code":"INVALID_SUCCESSOR","message":"$message"}"""
        ).use { client ->
            val error = assertThrows(AccountDeletionException::class.java) {
                runBlocking { AuthApi(client).deleteAccount(17L) }
            }
            assertEquals(HttpStatusCode.Conflict, error.status)
            assertEquals(message, error.message)
        }
    }

    @Test
    fun retainedFamilyContentDecodesZeroAsNoAuthor() {
        val task = Json.decodeFromString<TaskResponse>(
            """{"taskId":1,"familyGroupId":2,"creatorId":0,"assigneeId":null,
                "name":"Done","status":"done","points":10,"createdAt":"2026-12-11","updatedAt":"2026-12-11"}"""
        )
        val wish = Json.decodeFromString<WishResponse>(
            """{"wishId":1,"familyGroupId":2,"createdBy":0,"title":"Wish",
                "price":5,"status":"purchased","createdAt":"2026-12-11"}"""
        )
        assertNull(task.creatorId)
        assertNull(task.assigneeId)
        assertNull(wish.createdBy)
        assertEquals(10, task.points)
        assertEquals(5, wish.price)
    }

    @Test
    fun retainedFamilyContentKeepsPositiveAuthorIds() {
        val task = Json.decodeFromString<TaskResponse>(
            """{"taskId":1,"familyGroupId":2,"creatorId":42,
                "name":"Done","status":"done","points":10,"createdAt":"2026-12-11","updatedAt":"2026-12-11"}"""
        )
        val wish = Json.decodeFromString<WishResponse>(
            """{"wishId":1,"familyGroupId":2,"createdBy":42,"title":"Wish",
                "price":5,"status":"purchased","createdAt":"2026-12-11"}"""
        )
        assertEquals(42L, task.creatorId)
        assertEquals(42L, wish.createdBy)
    }

    private fun testClient(
        expectedSuccessor: Long?,
        status: HttpStatusCode,
        body: String = ""
    ): HttpClient = HttpClient(OkHttp) {
        defaultRequest { url("https://example.test/api/") }
        engine {
            addInterceptor { chain ->
                val request = chain.request()
                assertEquals("DELETE", request.method)
                assertEquals("/api/auth/me", request.url.encodedPath)
                assertEquals(expectedSuccessor?.toString(), request.url.queryParameter("successorUserId"))
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(status.value)
                    .message(status.description)
                    .body(body.toResponseBody())
                    .build()
            }
        }
    }
}
