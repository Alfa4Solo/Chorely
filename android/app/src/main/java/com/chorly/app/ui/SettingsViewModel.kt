
package com.chorly.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.auth.TokenStorage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val httpClient: HttpClient
) : ViewModel() {

    private val _isLoggedOut = MutableStateFlow(false)
    val isLoggedOut: StateFlow<Boolean> = _isLoggedOut

    fun logout() {
        viewModelScope.launch {
            try {
                tokenStorage.clearTokens()
                httpClient.authProvider<BearerAuthProvider>()?.clearToken()
                _isLoggedOut.value = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
