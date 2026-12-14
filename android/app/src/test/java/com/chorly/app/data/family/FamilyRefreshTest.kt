package com.chorly.app.data.family

import com.chorly.app.data.remote.AuthApi
import com.chorly.app.data.remote.FamilyApi
import com.chorly.app.ui.family.FamilyUiState
import com.chorly.app.ui.family.FamilyViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyRefreshTest {
    @Test
    fun firstFailureHasNoSnapshotAndRetryLoadsMembers() = withFamily { viewModel ->
        memberStatus = 503
        val failed = refresh(viewModel)
        assertNull(failed.family)
        assertNotNull(failed.error)

        memberStatus = 200
        val loaded = refresh(viewModel)
        assertEquals(listOf(1L), loaded.members.map { it.userId })
        assertEquals(listOf(1L), loaded.ratings.map { it.userId })
        assertNull(loaded.error)
    }

    @Test
    fun refreshFailureForSameAccountAndFamilyPreservesMembers() = withFamily { viewModel ->
        val loaded = refresh(viewModel)
        assertEquals(listOf(1L), loaded.members.map { it.userId })
        memberStatus = 503
        val failed = refresh(viewModel)
        assertNotNull(failed.error)
        assertEquals(loaded.family, failed.family)
        assertEquals(loaded.members, failed.members)
        assertEquals(loaded.ratings, failed.ratings)
    }

    @Test
    fun lastMemberListDoesNotKeepInviteCodeMissingFromFreshFamily() = withFamily { viewModel ->
        inviteCode = "AB12CD34"
        val loaded = refresh(viewModel)
        assertEquals("AB12CD34", loaded.family?.inviteCode)
        inviteCode = null
        memberStatus = 503

        val failed = refresh(viewModel)
        assertEquals(loaded.members, failed.members)
        assertNull(failed.family?.inviteCode)
    }

    @Test
    fun refreshFailureForAnotherAccountInSameFamilyDiscardsMembers() = withFamily { viewModel ->
        assertEquals(1, refresh(viewModel).members.size)
        userId = 2L
        memberStatus = 503
        assertNull(refresh(viewModel).family)
    }

    @Test
    fun refreshFailureAfterSwitchingFamilyDiscardsMembers() = withFamily { viewModel ->
        assertEquals(1, refresh(viewModel).members.size)
        familyId = 8L
        memberStatus = 503
        assertNull(refresh(viewModel).family)
    }

    private suspend fun refresh(viewModel: FamilyViewModel): FamilyUiState {
        viewModel.refreshFamilyDetails()
        return withTimeout(5_000) { viewModel.uiState.first { !it.isLoading } }
    }

    private fun withFamily(test: suspend Fixture.(FamilyViewModel) -> Unit) {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val fixture = Fixture()
            fixture.createClient().use { client ->
                runBlocking { fixture.test(FamilyViewModel(FamilyApi(client), AuthApi(client))) }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class Fixture {
        @Volatile var userId = 1L
        @Volatile var familyId = 7L
        @Volatile var memberStatus = 200
        @Volatile var inviteCode: String? = null

        fun createClient() = HttpClient(OkHttp) {
            expectSuccess = true
            defaultRequest { url("https://example.test/api/") }
            install(ContentNegotiation) { json() }
            engine {
                addInterceptor { chain ->
                    val request = chain.request()
                    val (status, body) = when (request.url.encodedPath) {
                        "/api/auth/me" -> 200 to
                            """{"userId":$userId,"email":"user@example.test","name":"User","role":"child","familyGroupId":$familyId}"""
                        "/api/families/$familyId" -> 200 to
                            """{"familyGroupId":$familyId,"name":"Family","ownerId":2,"createdAt":"2026-01-01","inviteCode":${inviteCode?.let { "\"$it\"" }}}"""
                        "/api/families/$familyId/members" -> memberStatus to
                            """[{"userId":1,"email":"user@example.test","name":"User","role":"child","isOwner":false,"familyJoinedAt":"2026-01-01"}]"""
                        "/api/families/$familyId/rating" -> 200 to
                            """[{"userId":1,"name":"User","points":0,"rank":1}]"""
                        else -> error("Unexpected URL: ${request.url}")
                    }
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(status)
                        .message(status.toString())
                        .header("Content-Type", "application/json")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
        }
    }
}
