package com.chorly.app.core.network

import com.chorly.app.data.auth.TokenStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.plugins.logging.DEFAULT
import kotlinx.serialization.json.Json
import javax.inject.Singleton
import com.chorly.app.data.auth.AuthTokensResponse
import com.chorly.app.data.auth.RefreshTokenRequest
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import com.chorly.app.BuildConfig
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.defaultRequest

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    }

    @Provides
    @Singleton
    fun provideHttpClient(
        tokenStorage: TokenStorage,
        serializationJson: Json
    ): HttpClient {
        return HttpClient(OkHttp) {

            // Без этого 4xx/5xx не бросают исключение и UI показывает
            // «успех» на упавший запрос.
            expectSuccess = true

            defaultRequest {
                url(BuildConfig.BASE_URL)
            }

            install(ContentNegotiation) {
                json(serializationJson)
            }

            if (BuildConfig.DEBUG) {
                install(Logging) {
                    logger = Logger.DEFAULT
                    level = LogLevel.INFO

                    sanitizeHeader { header ->
                        header == HttpHeaders.Authorization
                    }
                }
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 30_000
            }

            install(Auth) {
                bearer {
                    loadTokens {
                        tokenStorage.getTokens()?.let { tokens ->
                            BearerTokens(
                                accessToken = tokens.accessToken,
                                refreshToken = tokens.refreshToken
                            )
                        }
                    }

                    sendWithoutRequest { request ->
                        request.url.host == "chorly-app.shkillers.ru"
                    }

                    refreshTokens {
                        val currentRefreshToken = oldTokens?.refreshToken
                            ?: return@refreshTokens null

                        val response = try {
                            client.post("auth/refresh") {
                                markAsRefreshTokenRequest()
                                contentType(ContentType.Application.Json)
                                setBody(
                                    RefreshTokenRequest(
                                        refreshToken = currentRefreshToken
                                    )
                                )
                            }
                        } catch (exception: ClientRequestException) {
                            // С expectSuccess=true не-2xx бросает исключение,
                            // а нам нужно самим разрулить 401.
                            if (exception.response.status.value == 401) {
                                tokenStorage.clearTokens()
                            }
                            return@refreshTokens null
                        }

                        if (response.status.value == 401) {
                            tokenStorage.clearTokens()
                            return@refreshTokens null
                        }

                        if (response.status.value !in 200..299) {
                            return@refreshTokens null
                        }

                        val newTokens: AuthTokensResponse = response.body()

                        tokenStorage.saveTokens(
                            accessToken = newTokens.accessToken,
                            refreshToken = newTokens.refreshToken
                        )

                        BearerTokens(
                            accessToken = newTokens.accessToken,
                            refreshToken = newTokens.refreshToken
                        )
                    }
                }
            }
        }
    }
}
