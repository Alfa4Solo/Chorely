package com.chorly.app.data.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.tokenDataStore by preferencesDataStore(
    name = "auth_token"
)

class TokenStorage(private val appContext: Context) {

    @Volatile
    private var inMemoryAccessToken: String? = null

    @Volatile
    private var inMemoryRefreshToken: String? = null

    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        appContext.tokenDataStore.edit { preferences ->
            preferences[accessTokenKey] = accessToken
            preferences[refreshTokenKey] = refreshToken
        }

        inMemoryAccessToken = accessToken
        inMemoryRefreshToken = refreshToken
    }

    suspend fun getToken(): String? {
        inMemoryAccessToken?.let { return it }

        val preferences = appContext.tokenDataStore.data.first()
        val token = preferences[accessTokenKey]

        inMemoryAccessToken = token
        inMemoryRefreshToken = preferences[refreshTokenKey]

        return token
    }

    suspend fun getRefreshToken(): String? {
        inMemoryRefreshToken?.let { return it }

        val preferences = appContext.tokenDataStore.data.first()
        val token = preferences[refreshTokenKey]

        inMemoryRefreshToken = token
        inMemoryAccessToken = preferences[accessTokenKey]

        return token
    }

    suspend fun clearToken() {
        appContext.tokenDataStore.edit { preferences ->
            preferences.remove(accessTokenKey)
            preferences.remove(refreshTokenKey)
        }

        inMemoryAccessToken = null
        inMemoryRefreshToken = null
    }
}

