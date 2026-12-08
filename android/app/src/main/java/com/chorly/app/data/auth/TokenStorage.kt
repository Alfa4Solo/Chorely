
package com.chorly.app.data.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tokenDataStore by preferencesDataStore(
    name = "auth_token"
)

data class StoredAuthTokens(
    val accessToken: String,
    val refreshToken: String
)

@Singleton
class TokenStorage @Inject constructor(
    @param:ApplicationContext private val appContext: Context
) {
    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String
    ) {
        appContext.tokenDataStore.edit { preferences ->
            preferences[accessTokenKey] = accessToken
            preferences[refreshTokenKey] = refreshToken
        }
    }

    suspend fun getTokens(): StoredAuthTokens? {
        val preferences = appContext.tokenDataStore.data.first()

        val accessToken = preferences[accessTokenKey]
            ?: return null

        val refreshToken = preferences[refreshTokenKey]
            ?: return null

        return StoredAuthTokens(
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    suspend fun clearTokens() {
        appContext.tokenDataStore.edit { preferences ->
            preferences.remove(accessTokenKey)
            preferences.remove(refreshTokenKey)
        }
    }
}
